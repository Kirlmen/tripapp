package com.tripapp.backend.users.styles.trip;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface TripStyleAssignmentsRepository extends JpaRepository<TripStyleAssignments, TripStyleAssignmentsId> {
		List<TripStyleAssignments> findAllByTripId(Integer tripId);

	Iterable<? extends TripStyleAssignmentsId> id(TripStyleAssignmentsId id);
}

