package com.tripapp.backend.trips;

import com.tripapp.backend.cities.CityImageService;
import com.tripapp.backend.shared.exception.GeneralException;
import com.tripapp.backend.users.styles.trip.TripStyleService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for TripsService.
 * Verifies: trip retrieval by ID, not-found exception, and deletion delegation.
 */
@ExtendWith(MockitoExtension.class)
class TripsServiceTest {

    @Mock private TripsRepository tripsRepository;
    @Mock private TripsMapper tripsMapper;
    @Mock private TripStyleService tripStyleService;
    @Mock private CityImageService cityImageService;

    private TripsService tripsService;

    @BeforeEach
    void setUp() {
        tripsService = new TripsService(tripsRepository, tripsMapper, tripStyleService, cityImageService);
    }

    // ------------------------------------------------------------------ //
    //  Shared helper – builds a minimal Trips entity
    // ------------------------------------------------------------------ //
    private Trips buildTrip(Integer id, String providerId) {
        Trips t = new Trips();
        t.setId(id);
        t.setProviderId(providerId);
        t.setCountryCode("DE");
        t.setCity("Berlin");
        t.setStartDate(LocalDate.of(2026, 6, 1));
        t.setEndDate(LocalDate.of(2026, 6, 10));
        t.setStatus(TripsStatus.PLANNED);
        t.setCreatedAt(OffsetDateTime.now());
        t.setTripStyleAssignments(new LinkedHashSet<>());
        return t;
    }

    // ------------------------------------------------------------------ //
    //  TEST 1 – getTripByTripId returns the correct trip when it exists
    // ------------------------------------------------------------------ //
    @Test
    void getTripByTripId_ExistingId_ShouldReturnResponseTrips() {
        // Arrange
        Trips entity = buildTrip(42, "user-123");
        ResponseTrips expectedDto = new ResponseTrips(42, "DE", "Berlin",
                LocalDate.of(2026, 6, 1), LocalDate.of(2026, 6, 10),
                TripsStatus.PLANNED, null);

        when(tripsRepository.findWithTripStyleAssignmentsById(42)).thenReturn(Optional.of(entity));
        when(tripsMapper.toResponseTripDto(entity)).thenReturn(expectedDto);

        // Act
        ResponseTrips result = tripsService.getTripByTripId(42);

        // Assert
        assertNotNull(result);
        assertEquals(42, result.id());
        assertEquals("Berlin", result.city());
    }

    // ------------------------------------------------------------------ //
    //  TEST 2 – getTripByTripId throws GeneralException when trip is missing
    // ------------------------------------------------------------------ //
    @Test
    void getTripByTripId_NonExistingId_ShouldThrowGeneralException() {
        // Arrange
        when(tripsRepository.findWithTripStyleAssignmentsById(999)).thenReturn(Optional.empty());

        // Act & Assert
        assertThrows(GeneralException.class,
                () -> tripsService.getTripByTripId(999),
                "Fetching a non-existing trip ID should throw GeneralException");
    }

    // ------------------------------------------------------------------ //
    //  TEST 3 – deleteTrip delegates to the repository exactly once
    // ------------------------------------------------------------------ //
    @Test
    void deleteTrip_ValidId_ShouldCallRepositoryDeleteById() {
        // Arrange
        int tripId    = 7;
        String userId = "user-ABC";

        doNothing().when(tripsRepository).deleteById(tripId);

        // Act
        tripsService.deleteTrip(tripId, userId);

        // Assert
        verify(tripsRepository, times(1)).deleteById(tripId);
    }
}


