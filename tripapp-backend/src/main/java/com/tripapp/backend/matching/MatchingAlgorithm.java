package com.tripapp.backend.matching;

import com.tripapp.backend.home.home_MatchingResult;
import com.tripapp.backend.social.friendship.FriendshipStatus;
import com.tripapp.backend.trips.Trips;
import com.tripapp.backend.users.UserKnownLanguages;
import com.tripapp.backend.users.Users;
import com.tripapp.backend.users.UsersMapper;
import com.tripapp.backend.users.interests.Interest;
import com.tripapp.backend.users.interests.UserInterestAssignment;
import com.tripapp.backend.users.styles.traveler.TravelerStyles;
import com.tripapp.backend.users.styles.traveler.UserTravelerStyles;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

import static com.tripapp.backend.shared.util.TripappUtility.calculateAge;
import static com.tripapp.backend.shared.util.TripappUtility.calculateMatchingDays;

/**
 * Core matching algorithm for recommending compatible travel companions.
 * <p>
 * This algorithm uses a weighted scoring system based on Jaccard similarity for set-based features
 * and custom scoring functions for date overlap and age compatibility. Scores are normalized to [0, 1]
 * range for each feature, then weighted and combined into a final compatibility score.
 * <p>
 * <strong>Scoring Features:</strong>
 * <ul>
 *   <li><strong>Date Overlap (30%)</strong>: Jaccard similarity of trip date ranges</li>
 *   <li><strong>Language (20%)</strong>: Shared languages between users</li>
 *   <li><strong>Age (20%)</strong>: Age difference normalized by max acceptable difference</li>
 *   <li><strong>Traveler Style (15%)</strong>: Matching travel preferences (Adventure, Budget, etc.)</li>
 *   <li><strong>Interest (15%)</strong>: Shared interests (Hiking, Photography, etc.)</li>
 *   <li><strong>Relationship Penalty</strong>: Negative score for blocked/rejected/deleted relationships</li>
 * </ul>
 * <p>
 * <strong>Relationship Penalties:</strong> Users with negative relationship status receive score reductions:
 * <ul>
 *   <li>BLOCKED: -0.80 (severe penalty, effectively eliminates from results)</li>
 *   <li>DELETED: -0.60 (strong penalty)</li>
 *   <li>REJECTED: -0.40 (moderate penalty)</li>
 * </ul>
 * <p>
 * <strong>Performance:</strong> Uses batch-fetched relationship data via HashMap for O(1) lookups
 * during scoring, avoiding N+1 query problems.
 *
 * @author Volkan Bayrak
 * @see MatchingService
 * @see MatchingCriteria
 */
@Component
@RequiredArgsConstructor
public class MatchingAlgorithm {
	private final UsersMapper usersMapper;

	public static Integer MAX_AGE_DIFF = 10;

	/**
	 * Ranks all candidate users by compatibility score and returns top matches.
	 * <p>
	 * Calculates a weighted compatibility score for each candidate based on multiple features
	 * (date overlap, language, age, style, interests, relationship status), sorts candidates
	 * by descending score, and returns the top N results.
	 * <p>
	 * The relationship map is used to apply penalties for users with negative relationship
	 * statuses (blocked, rejected, deleted) to push them down in rankings or eliminate them.
	 *
	 * @param currentUser the user requesting recommendations
	 * @param currentUserTrip the current user's trip details (dates, location)
	 * @param candidates list of candidate users with their trip details
	 * @param criteria weight configuration for scoring features
	 * @param relationshipMap pre-fetched map of candidate ID → relationship status with current user
	 * @param limit maximum number of results to return
	 * @return list of matching results sorted by compatibility score (highest first), limited to top N
	 */
	public List<home_MatchingResult> rankCandidates(
			Users currentUser,
			Trips currentUserTrip,
			List<Candidate> candidates,
			MatchingCriteria criteria,
			Map<String, FriendshipStatus> relationshipMap,
			int limit) {
		return candidates.stream()
				.map(c -> new home_MatchingResult(
						usersMapper.mapToUserMatchingDto(c.user),
						c.trip.getStartDate(),
						c.trip.getEndDate(),
						calculateMatchingDays(currentUserTrip, c.trip),
						calculateScore(currentUser, currentUserTrip, c.user, c.trip, relationshipMap, criteria)
				))
				.sorted(Comparator.comparingDouble(home_MatchingResult::score).reversed())
				.limit(limit)
				.toList();
	}

	/**
	 * Calculates the total compatibility score between current user and a candidate.
	 * <p>
	 * Combines weighted scores from multiple features:
	 * <ul>
	 *   <li>Date overlap score × date weight</li>
	 *   <li>Style similarity score × style weight</li>
	 *   <li>Language compatibility score × language weight</li>
	 *   <li>Age compatibility score × age weight</li>
	 *   <li>Interest similarity score × interest weight</li>
	 *   <li>Relationship penalty score × relationship penalty weight</li>
	 * </ul>
	 * <p>
	 * Each component score is normalized to [0, 1] range before weighting.
	 * Relationship penalties are subtracted from the total score.
	 *
	 * @param current the current user requesting recommendations
	 * @param currentUserTrip the current user's trip details
	 * @param candidate the candidate user being evaluated
	 * @param candidateTrip the candidate's trip details
	 * @param relationshipMap map of candidate IDs to their relationship status with current user
	 * @param criteria weight configuration for each scoring feature
	 * @return total weighted compatibility score (can be negative if strong penalties apply)
	 */
	private double calculateScore(Users current, Trips currentUserTrip, Users candidate,
	                              Trips candidateTrip, Map<String, FriendshipStatus> relationshipMap, MatchingCriteria criteria) {
		double score = 0;
		score += dateOverlapScore(currentUserTrip, candidateTrip) * criteria.dateWeight();
		score += styleSimilarityScore(current, candidate) * criteria.travelerStyleWeight();
		score += languageScore(current, candidate) * criteria.languageWeight();
		score += ageScore(current, candidate, MAX_AGE_DIFF) * criteria.ageWeight();
		score += interestSimilarityScore(current,candidate) * criteria.interestWeight();
		score -= relationshipNegativityScore(candidate, relationshipMap) * criteria.relationshipNegativity();
		return score;
	}

	/**
	 * Calculates age compatibility score based on age difference.
	 * <p>
	 * Uses linear normalization: score = 1 - (ageDiff / maxDiff)
	 * <p>
	 * Examples with maxDiff=10:
	 * <ul>
	 *   <li>Same age (diff=0): score = 1.0</li>
	 *   <li>5 years apart: score = 0.5</li>
	 *   <li>10+ years apart: score = 0.0</li>
	 * </ul>
	 *
	 * @param current the current user
	 * @param candidate the candidate user
	 * @param maxDiff maximum acceptable age difference (typically 10 years)
	 * @return normalized age compatibility score [0.0, 1.0]
	 */
	private double ageScore(Users current, Users candidate, Integer maxDiff) {
		int ageDiff = Math.abs(calculateAge(current) - calculateAge(candidate));
		double score = 1.0 - (double) ageDiff / maxDiff;
		return Math.max(0.0, score);
	}

	/**
	 * Calculates language compatibility using Jaccard similarity.
	 * <p>
	 * More shared languages = higher score. Uses Jaccard index: |intersection| / |union|
	 *
	 * @param current the current user
	 * @param candidate the candidate user
	 * @return Jaccard similarity score [0.0, 1.0]
	 */
	private double languageScore(Users current, Users candidate) {
		Set<String> currentLanguages = current.getUserKnownLanguages().stream()
				.map(UserKnownLanguages::getLanguages)
				.collect(Collectors.toSet());

		Set<String> candidateLanguages = candidate.getUserKnownLanguages().stream()
				.map(UserKnownLanguages::getLanguages)
				.collect(Collectors.toSet());

		return computeJaccardSimilarity(currentLanguages, candidateLanguages);
	}

	/**
	 * Calculates traveler style similarity using Jaccard index.
	 * <p>
	 * Compares user's traveler style preferences (e.g., Adventure, Budget, Luxury, Cultural).
	 * Uses Jaccard similarity: |intersection| / |union|
	 * <p>
	 * Example: User A [Adventure, Budget] vs User B [Adventure, Luxury]
	 * <ul>
	 *   <li>Intersection: {Adventure} = 1</li>
	 *   <li>Union: {Adventure, Budget, Luxury} = 3</li>
	 *   <li>Score: 1/3 ≈ 0.33</li>
	 * </ul>
	 *
	 * @param current the current user
	 * @param candidate the candidate user
	 * @return Jaccard similarity score [0.0, 1.0]
	 */
	private double styleSimilarityScore(Users current, Users candidate) {
		Set<TravelerStyles> currentStyles = current.getUserTravelerStyles().stream()
				.map(UserTravelerStyles::getTravelerStyle)
				.collect(Collectors.toSet());

		Set<TravelerStyles> candidateStyles = candidate.getUserTravelerStyles().stream()
				.map(UserTravelerStyles::getTravelerStyle)
				.collect(Collectors.toSet());

		return computeJaccardSimilarity(currentStyles, candidateStyles);
	}

	/**
	 * Calculates interest similarity using Jaccard index.
	 * <p>
	 * Compares user's interests (e.g., Hiking, Photography, Museums, Food).
	 * Uses Jaccard similarity: |intersection| / |union|
	 *
	 * @param current the current user
	 * @param candidate the candidate user
	 * @return Jaccard similarity score [0.0, 1.0]
	 */
	private double interestSimilarityScore(Users current, Users candidate){
		Set<Interest> currentInterests = current.getUserInterestAssignments().stream()
				.map(UserInterestAssignment::getInterest)
				.collect(Collectors.toSet());

		Set<Interest> candidateInterests = candidate.getUserInterestAssignments().stream()
				.map(UserInterestAssignment::getInterest)
				.collect(Collectors.toSet());

		return computeJaccardSimilarity(currentInterests, candidateInterests);
	}

	/**
	 * Calculates Jaccard similarity between two sets: |A ∩ B| / |A ∪ B|
	 * Returns 1.0 if both sets are empty (considered identical).
	 *
	 * @param currentSet The current user's feature set
	 * @param candidateSet The candidate user's feature set
	 * @return Jaccard similarity score [0.0, 1.0]
	 */
	private <T> double computeJaccardSimilarity(Set<T> currentSet, Set<T> candidateSet){
		// Create to avoid mutating the original set
		Set<T> intersection = new HashSet<>(currentSet);
		intersection.retainAll(candidateSet);

		Set<T> union = new HashSet<>(currentSet);
		union.addAll(candidateSet);

		int unionCount = union.size();
		int intersectionCount = intersection.size();

		if (unionCount == 0) {
			return 0;
		}

		return (double) intersectionCount / unionCount;
	}

	/**
	 * Calculates date overlap score using Jaccard similarity on date ranges.
	 * <p>
	 * Treats trip date ranges as sets and calculates: overlap / (totalDays1 + totalDays2 - overlap)
	 * <p>
	 * Example: Trip A (Jan 10-20, 11 days) vs Trip B (Jan 15-25, 11 days)
	 * <ul>
	 *   <li>Overlap: Jan 15-20 = 6 days</li>
	 *   <li>Union: 11 + 11 - 6 = 16 days</li>
	 *   <li>Score: 6/16 = 0.375</li>
	 * </ul>
	 * <p>
	 * Returns 0.0 if either trip has null dates or no overlap exists.
	 *
	 * @param t1 first trip
	 * @param t2 second trip
	 * @return date overlap score [0.0, 1.0]
	 */
	private double dateOverlapScore(Trips t1, Trips t2) {

		if (t1.getStartDate() == null || t1.getEndDate() == null ||
				t2.getStartDate() == null || t2.getEndDate() == null) {
			return 0.0;
		}

		long overlap = calculateMatchingDays(t1, t2);
		long sizeA   = ChronoUnit.DAYS.between(t1.getStartDate(), t1.getEndDate()) + 1;
		long sizeB   = ChronoUnit.DAYS.between(t2.getStartDate(), t2.getEndDate()) + 1;
		long union   = sizeA + sizeB - overlap;
		if (union == 0) {
			//safeguard
			return 1.0;
		}
		return (double) overlap / union;
	}

	/**
	 * Calculates relationship penalty multiplier based on friendship status.
	 * <p>
	 * Returns a penalty multiplier that gets multiplied by {@link MatchingCriteria#relationshipNegativity()}
	 * and subtracted from the total score. Higher values result in stronger penalties.
	 * <p>
	 * <strong>Penalty Levels:</strong>
	 * <ul>
	 *   <li><strong>BLOCKED</strong>: 2.0 × 0.40 = -0.80 penalty (severe, effectively eliminates candidate)</li>
	 *   <li><strong>DELETED</strong>: 1.5 × 0.40 = -0.60 penalty (strong)</li>
	 *   <li><strong>REJECTED</strong>: 1.0 × 0.40 = -0.40 penalty (moderate)</li>
	 *   <li><strong>No relationship or other status</strong>: 0.0 (no penalty)</li>
	 * </ul>
	 * <p>
	 * Uses pre-fetched relationship map for O(1) lookup to avoid N+1 query problems.
	 *
	 * @param candidate the candidate user being evaluated
	 * @param relationshipMap pre-fetched map of candidate provider ID → friendship status
	 * @return penalty multiplier [0.0, 2.0] to be applied against relationship weight
	 */
	private double relationshipNegativityScore(Users candidate, Map<String, FriendshipStatus> relationshipMap){
		FriendshipStatus status = relationshipMap.get(candidate.getProviderId());
		if(status == FriendshipStatus.BLOCKED){ //blocked is filtered out already on service class.
			return 2.0;
		} else if(status == FriendshipStatus.DELETED){
			return 1.5;
		} else if(status == FriendshipStatus.REJECTED){
			return 1.0;
		} else {
			return 0.0;
		}
	}

	/**
	 * Wrapper record pairing a user with their trip details.
	 * <p>
	 * Used as input to the matching algorithm to keep user and trip data together
	 * during scoring and ranking operations.
	 *
	 * @param user the candidate user entity with full profile details
	 * @param trip the candidate's trip entity with date and location information
	 */
	public record Candidate(Users user, Trips trip) {}
}
