package com.tripapp.backend.users.styles.trip;

import com.tripapp.backend.shared.exception.ErrorCode;
import com.tripapp.backend.shared.exception.GeneralException;
import com.tripapp.backend.trips.RequestPatchTrips;
import com.tripapp.backend.trips.Trips;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static com.tripapp.backend.shared.constants.AppConstants.STYLES_CACHE_NAME;
import static com.tripapp.backend.shared.constants.AppConstants.TRIP_STYLE_CACHE_KEY;

@Service
@RequiredArgsConstructor
public class TripStyleService {

	private final TripStyleAssignmentsRepository assignmentsRepository;
	private final TripStylesRepository stylesRepository;
	private final TripStyleAssignmentsMapper mapper;
	private final EntityManager em;

	@Cacheable(value = STYLES_CACHE_NAME, key = TRIP_STYLE_CACHE_KEY)
	public List<TripStyles> getAllTripStyles() {
		return stylesRepository.findAllByOrderByIdAsc();
	}

	public List<TripStyleAssignments> getTripStylesByTripId(Integer tripId) {
		return assignmentsRepository.findAllByTripId(tripId);
	}

	public TripStyles getReference(Integer id) {
		return stylesRepository.getReferenceById(id);
	}

	@Transactional
	public TripStyleAssignments saveStyleAssignment(TripStyleAssignments assignment) {
		return assignmentsRepository.save(assignment);
	}
	@Transactional
	public List<TripStyleAssignments> saveAllStyleAssignment(List<TripStyleAssignments> assignments) {
		return assignmentsRepository.saveAllAndFlush(assignments);
	}

	@Transactional
	public void deleteStyleAssignments(List<RequestTripStyleAssignment> dtoList) {
		List<TripStyleAssignmentsId> idList = dtoList.stream()
				.map(mapper::toEntity)
				.toList();
		try {
			assignmentsRepository.deleteAllById(idList);
		} catch (Exception e) {
			throw new GeneralException(ErrorCode.TRIP_STYLE_ASSIGNMENT_FAILED);
		}
	}

	@Transactional
	public List<TripStyleAssignments> addTripStyleAssignments(List<RequestTripStyleAssignment> dtoList) {
		List<TripStyleAssignments> entityList = dtoList.stream()
				.map(mapper::toEntity)
				.map(id -> {
					Trips trips = em.getReference(Trips.class, id.getTripId());
					TripStyles tripStyles = em.getReference(TripStyles.class, id.getTripStyleId());
					return TripStyleAssignments.of(trips, tripStyles);
				})
				.toList();
		try {
			return assignmentsRepository.saveAllAndFlush(entityList);
		} catch (Exception e) {
			throw new GeneralException(ErrorCode.TRIP_STYLE_ASSIGNMENT_FAILED);
		}
	}

	@Transactional
	public List<TripStyleAssignments>  updateTripStyles(RequestPatchTrips requestDto) {
		if(requestDto.tripStyleId() == null){
			throw new GeneralException(ErrorCode.TRIP_STYLE_NOT_FOUND);
		}
		List<Integer> dbStyleIdList = assignmentsRepository.findAllByTripId(requestDto.id())
				.stream()
				.map(id -> id.getId().getTripStyleId())
				.toList();

		if(dbStyleIdList.isEmpty()){
			List<TripStyleAssignments> idsToAdd = requestDto.tripStyleId().stream()
					.map(id -> {
						Trips trips = em.getReference(Trips.class, requestDto.id());
						TripStyles tripStyles = em.getReference(TripStyles.class, id);
						return TripStyleAssignments.of(trips, tripStyles);
					})
					.toList();
			return saveAllStyleAssignment(idsToAdd);
		}

		//reduction
		//transfers the styleIds that does not exist in the requestDto.
		List<TripStyleAssignmentsId> idsToDelete = dbStyleIdList.stream()
				.filter(id -> !requestDto.tripStyleId().contains(id))
				.map(id -> new TripStyleAssignmentsId(requestDto.id(), id))
				.toList();

		//adding the difference
		List<TripStyleAssignments> idsToAdd = requestDto.tripStyleId().stream()
				.filter(id -> !dbStyleIdList.contains(id))
				.map(id -> {
					Trips trips = em.getReference(Trips.class, requestDto.id());
					TripStyles tripStyles = em.getReference(TripStyles.class, id);
					return TripStyleAssignments.of(trips, tripStyles);
				})
				.toList();
		try {
			assignmentsRepository.deleteAllById(idsToDelete);
			return assignmentsRepository.saveAllAndFlush(idsToAdd);

		} catch (Exception e) {
			throw new GeneralException(ErrorCode.TRIP_STYLE_ASSIGNMENT_FAILED);
		}
	}


}
