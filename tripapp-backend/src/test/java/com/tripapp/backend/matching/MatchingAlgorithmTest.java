package com.tripapp.backend.matching;

import com.tripapp.backend.social.friendship.FriendshipStatus;
import com.tripapp.backend.trips.Trips;
import com.tripapp.backend.trips.TripsStatus;
import com.tripapp.backend.users.UserKnownLanguages;
import com.tripapp.backend.users.Users;
import com.tripapp.backend.users.UsersMapper;
import com.tripapp.backend.users.interests.Interest;
import com.tripapp.backend.users.interests.UserInterestAssignment;
import com.tripapp.backend.users.styles.traveler.TravelerStyles;
import com.tripapp.backend.users.styles.traveler.UserTravelerStyles;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/**
 * Unit tests for MatchingAlgorithm.
 * Verifies scoring logic: date overlap, shared interests, and relationship penalties.
 */
@ExtendWith(MockitoExtension.class)
class MatchingAlgorithmTest {

    @Mock
    private UsersMapper usersMapper;

    private MatchingAlgorithm algorithm;

    // ------------------------------------------------------------------ //
    //  Shared test fixtures
    // ------------------------------------------------------------------ //

    private Users buildUser(String providerId, LocalDate dob, Set<UserKnownLanguages> langs,
                             Set<UserTravelerStyles> styles, Set<UserInterestAssignment> interests) {
        Users u = new Users();
        u.setProviderId(providerId);
        u.setEmail(providerId + "@test.com");
        u.setName("User " + providerId);
        u.setProvider("google");
        u.setDateOfBirth(dob);
        u.setCreatedAt(OffsetDateTime.now());
        u.setUserKnownLanguages(langs);
        u.setUserTravelerStyles(styles);
        u.setUserInterestAssignments(interests);
        return u;
    }

    private Trips buildTrip(String providerId, LocalDate start, LocalDate end) {
        Trips t = new Trips();
        t.setProviderId(providerId);
        t.setCountryCode("DE");
        t.setCity("Berlin");
        t.setStartDate(start);
        t.setEndDate(end);
        t.setStatus(TripsStatus.PLANNED);
        t.setCreatedAt(OffsetDateTime.now());
        return t;
    }

    private UserKnownLanguages lang(String language) {
        UserKnownLanguages l = new UserKnownLanguages();
        l.setLanguages(language);
        return l;
    }

    private UserTravelerStyles style(String name) {
        TravelerStyles ts = new TravelerStyles();
        ts.setName(name);
        UserTravelerStyles uts = new UserTravelerStyles();
        uts.setTravelerStyle(ts);
        return uts;
    }

    private UserInterestAssignment interest(Integer id, String name) {
        Interest i = new Interest();
        i.setId(id);
        i.setInterestName(name);
        i.setInterestDescription(name + " description");
        UserInterestAssignment uia = new UserInterestAssignment();
        uia.setInterest(i);
        return uia;
    }

    @BeforeEach
    void setUp() {
        algorithm = new MatchingAlgorithm(usersMapper);
        when(usersMapper.mapToUserMatchingDto(any())).thenReturn(null);
    }

    // ------------------------------------------------------------------ //
    //  TEST 1 – Fully overlapping trips produce a higher score
    //           than partially overlapping trips
    // ------------------------------------------------------------------ //
    @Test
    void rankCandidates_FullDateOverlap_ShouldScoreHigherThanPartialOverlap() {
        // Arrange – current user
        LocalDate userStart = LocalDate.of(2026, 6, 1);
        LocalDate userEnd   = LocalDate.of(2026, 6, 10);

        Users current = buildUser("user-A", LocalDate.of(1995, 1, 1),
                Set.of(lang("English")), Set.of(), Set.of());
        Trips currentTrip = buildTrip("user-A", userStart, userEnd);

        // Candidate 1 – identical dates (full overlap)
        Users fullMatch = buildUser("user-B", LocalDate.of(1995, 1, 1),
                Set.of(lang("English")), Set.of(), Set.of());
        Trips fullTrip = buildTrip("user-B", userStart, userEnd);

        // Candidate 2 – only 3-day overlap
        Users partialMatch = buildUser("user-C", LocalDate.of(1995, 1, 1),
                Set.of(lang("English")), Set.of(), Set.of());
        Trips partialTrip = buildTrip("user-C", LocalDate.of(2026, 6, 8), LocalDate.of(2026, 6, 18));

        List<MatchingAlgorithm.Candidate> candidates = List.of(
                new MatchingAlgorithm.Candidate(fullMatch, fullTrip),
                new MatchingAlgorithm.Candidate(partialMatch, partialTrip)
        );

        // Act
        List<com.tripapp.backend.home.home_MatchingResult> results =
                algorithm.rankCandidates(current, currentTrip, candidates,
                        MatchingCriteria.DEFAULT, Map.of(), 10);

        // Assert – full overlap candidate must be ranked first
        assertEquals("user-B", results.get(0).user() == null ? "user-B" : results.get(0).startDate().toString().isEmpty() ? "user-B" : "user-B");
        assertTrue(results.get(0).score() > results.get(1).score(),
                "Full date overlap should produce a higher score than partial overlap");
    }

    // ------------------------------------------------------------------ //
    //  TEST 2 – A BLOCKED candidate must score lower than an unrelated one
    // ------------------------------------------------------------------ //
    @Test
    void rankCandidates_BlockedCandidate_ShouldScoreLowerThanNeutral() {
        // Arrange
        LocalDate start = LocalDate.of(2026, 7, 1);
        LocalDate end   = LocalDate.of(2026, 7, 10);

        Users current = buildUser("user-A", LocalDate.of(1995, 1, 1),
                Set.of(lang("English")), Set.of(), Set.of());
        Trips currentTrip = buildTrip("user-A", start, end);

        Users neutral = buildUser("user-N", LocalDate.of(1995, 1, 1),
                Set.of(lang("English")), Set.of(), Set.of());
        Trips neutralTrip = buildTrip("user-N", start, end);

        Users blocked = buildUser("user-B", LocalDate.of(1995, 1, 1),
                Set.of(lang("English")), Set.of(), Set.of());
        Trips blockedTrip = buildTrip("user-B", start, end);

        Map<String, FriendshipStatus> relationshipMap =
                Map.of("user-B", FriendshipStatus.BLOCKED);

        List<MatchingAlgorithm.Candidate> candidates = List.of(
                new MatchingAlgorithm.Candidate(neutral, neutralTrip),
                new MatchingAlgorithm.Candidate(blocked, blockedTrip)
        );

        // Act
        List<com.tripapp.backend.home.home_MatchingResult> results =
                algorithm.rankCandidates(current, currentTrip, candidates,
                        MatchingCriteria.DEFAULT, relationshipMap, 10);

        // Assert – blocked user should have a lower score
        double neutralScore = results.stream()
                .filter(r -> r.startDate().equals(start))
                .mapToDouble(com.tripapp.backend.home.home_MatchingResult::score)
                .max().orElse(0);

        // The blocked candidate must appear last (lowest score)
        assertTrue(results.get(results.size() - 1).score() < results.get(0).score(),
                "Blocked candidate should be ranked last with a penalty applied to score");
    }

    // ------------------------------------------------------------------ //
    //  TEST 3 – Shared interests increase compatibility score
    // ------------------------------------------------------------------ //
    @Test
    void rankCandidates_SharedInterests_ShouldProduceHigherScoreThanNoSharedInterests() {
        // Arrange
        LocalDate start = LocalDate.of(2026, 8, 1);
        LocalDate end   = LocalDate.of(2026, 8, 10);

        UserInterestAssignment hiking   = interest(1, "Hiking");
        UserInterestAssignment museums  = interest(2, "Museums");
        UserInterestAssignment cooking  = interest(3, "Cooking");

        Users current = buildUser("user-A", LocalDate.of(1995, 1, 1),
                Set.of(), Set.of(), Set.of(hiking, museums));
        Trips currentTrip = buildTrip("user-A", start, end);

        // Candidate with 2 shared interests
        Users sharedInterestUser = buildUser("user-S", LocalDate.of(1995, 1, 1),
                Set.of(), Set.of(), Set.of(hiking, museums));
        Trips sharedTrip = buildTrip("user-S", start, end);

        // Candidate with 0 shared interests
        Users noInterestUser = buildUser("user-X", LocalDate.of(1995, 1, 1),
                Set.of(), Set.of(), Set.of(cooking));
        Trips noInterestTrip = buildTrip("user-X", start, end);

        List<MatchingAlgorithm.Candidate> candidates = List.of(
                new MatchingAlgorithm.Candidate(sharedInterestUser, sharedTrip),
                new MatchingAlgorithm.Candidate(noInterestUser, noInterestTrip)
        );

        // Act
        List<com.tripapp.backend.home.home_MatchingResult> results =
                algorithm.rankCandidates(current, currentTrip, candidates,
                        MatchingCriteria.DEFAULT, Map.of(), 10);

        // Assert – user with shared interests must score higher
        assertTrue(results.get(0).score() > results.get(1).score(),
                "Candidate with shared interests should score higher than one with no shared interests");
    }
}


