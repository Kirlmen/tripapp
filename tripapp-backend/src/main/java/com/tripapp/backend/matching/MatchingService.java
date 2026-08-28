package com.tripapp.backend.matching;

import com.tripapp.backend.home.home_MatchingResult;
import com.tripapp.backend.home.home_RequestCityUserMatch;
import com.tripapp.backend.shared.constants.AppConstants;
import com.tripapp.backend.shared.exception.ErrorCode;
import com.tripapp.backend.shared.exception.GeneralException;
import com.tripapp.backend.shared.util.TripappUtility;
import com.tripapp.backend.social.friendship.Friendship;
import com.tripapp.backend.social.friendship.FriendshipService;
import com.tripapp.backend.social.friendship.FriendshipStatus;
import com.tripapp.backend.trips.Trips;
import com.tripapp.backend.trips.TripsService;
import com.tripapp.backend.trips.TripsStatus;
import com.tripapp.backend.users.UserService;
import com.tripapp.backend.users.Users;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Service
@RequiredArgsConstructor
public class MatchingService {
	public static final int DEFAULT_RECOMMENDATION_LIMIT = 150;
	private final TripsService tripsService;
	private final UserService userService;
	private final FriendshipService friendshipService;
	private final MatchingAlgorithm matchingAlgorithm;

	/**
	 * Recommends compatible travel companions for a user's trip to a specific city.
	 * <p>
	 * <strong>Workflow:</strong>
	 * <ol>
	 *   <li>Find all users with trips to the same destination (with optional date overlap filtering)</li>
	 *   <li>Batch-fetch user profiles with details (styles, interests, languages)</li>
	 *   <li>Batch-fetch friendship relationships to identify blocked/rejected users</li>
	 *   <li>Build candidate list excluding current user</li>
	 *   <li>Run matching algorithm to score and rank candidates</li>
	 *   <li>Shuffle top 10 results for variety</li>
	 *   <li>Return top N matches (default 150)</li>
	 * </ol>
	 * <p>
	 * If the current user doesn't have a trip to that destination but is exploring,
	 * a virtual trip is created using the provided dates for matching purposes.
	 * <p>
	 * <strong>Performance:</strong> Uses batch queries to load all user data and relationships
	 * in 2-3 queries total instead of N+1 queries.
	 *
	 * @param currentUserId the provider ID of the user requesting recommendations
	 * @param dto request containing city, country, and optional date range for filtering
	 * @return list of matching results sorted by compatibility score, limited to 150, with top 10 shuffled
	 * @throws GeneralException with {@link ErrorCode#MATCHING_NO_RESULTS} if no trips found to that destination
	 */
	@Cacheable(value = AppConstants.MATCHED_PEOPLE_CACHE_NAME, key = "#currentUserId + #dto")
	public List<home_MatchingResult> recommendPeopleForTrip(String currentUserId, home_RequestCityUserMatch dto){
		List<Trips> tripsList;
		if(dto.startDate() != null){
			tripsList = tripsService.findOverlappingTrips(
					dto.cityName(), dto.countryCode(), TripsStatus.PLANNED, dto.startDate(), dto.endDate());
		}else {
			//else -> find trips to that place without overlapping dates.
			tripsList = tripsService.findTripsByCityCountryAndStatus(
					dto.cityName(), dto.countryCode(), TripsStatus.PLANNED);
		}

		if(tripsList.isEmpty()){
			throw new GeneralException(ErrorCode.MATCHING_NO_RESULTS);
		}

		//extract providerIds so we can query the details of these users at once.
		List<String> providerIds = tripsList.stream()
				.map(Trips::getProviderId)
				.distinct()
				.toList();

		//include current user in batch fetch
		List<String> allProviderIds = providerIds.contains(currentUserId)
				? providerIds
				: Stream.concat(providerIds.stream(), Stream.of(currentUserId))
						.toList();

		//pull user data with details (styles, interests etc.)
		Map<String, Users> usersMap = userService.fetchUsersWithDetailsBatch(allProviderIds);

		//map trips to users. this is our main collection for the algorithm's data.
		Map<Users, Trips> userTripMap = tripsList.stream()
				.filter(trip -> usersMap.containsKey(trip.getProviderId()))
				.collect(Collectors.toMap(
						trip -> usersMap.get(trip.getProviderId()),
						trip -> trip,
						(existing, replacement) -> existing
				));

		//get current user entry (always exists now since we included them in batch)
		Users currentUser = usersMap.get(currentUserId);
		Trips currentUserTrip = userTripMap.entrySet().stream()
				.filter(e -> e.getKey().getProviderId().equals(currentUserId))
				.map(Map.Entry::getValue)
				.findFirst()
				.orElseGet(() -> {
					//create virtual trip if current user isn't traveling but checking that place.
					Trips trip = new Trips(dto.startDate(), dto.endDate(), TripsStatus.PLANNED);
					userTripMap.put(currentUser, trip);
					return trip;
				});

		//relationships with current user.
		List<Friendship> friendshipList = friendshipService.getFriendshipsInBatch(currentUserId, allProviderIds);
		Map<String, FriendshipStatus> relationshipMap = new HashMap<>();

		//build candidate list except currentUser ++ eliminating the blocked relations.
		List<MatchingAlgorithm.Candidate> candidates = userTripMap.entrySet().stream()
				.filter(e -> !e.getKey().getProviderId().equals(currentUserId))
				.filter(e -> e.getValue().getStartDate() != null && e.getValue().getEndDate() != null) //guard to null dates.
				.filter(e -> {
					// Filter out blocked/rejected users
					FriendshipStatus status = relationshipMap.get(e.getKey().getProviderId());
					return status != FriendshipStatus.BLOCKED;
				})
				.map(e -> new MatchingAlgorithm.Candidate(e.getKey(), e.getValue()))
				.toList();

		for(Friendship f : friendshipList){
			String candidateId;
			if(Objects.equals(f.getSentUser().getProviderId(), currentUserId)){
				candidateId = f.getReceivedUser().getProviderId();
			}else {
				candidateId = f.getSentUser().getProviderId();
			}
			relationshipMap.put(candidateId, f.getStatus());
		}

		List<home_MatchingResult> resultList = matchingAlgorithm.rankCandidates(
				currentUser, currentUserTrip, candidates,
				MatchingCriteria.DEFAULT, relationshipMap, DEFAULT_RECOMMENDATION_LIMIT);

		//top 10 shuffling.
		if(resultList.size() >= 10){
			return TripappUtility.shuffleTopElements(resultList, 9);
		}else {
			return resultList;
		}

	}
}
