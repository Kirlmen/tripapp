package com.tripapp.backend.users.styles.traveler;


import com.tripapp.backend.shared.exception.ErrorCode;
import com.tripapp.backend.shared.exception.GeneralException;
import com.tripapp.backend.users.Users;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.util.List;

import static com.tripapp.backend.shared.constants.AppConstants.STYLES_CACHE_NAME;
import static com.tripapp.backend.shared.constants.AppConstants.TRAVELER_STYLE_CACHE_KEY;

@Service
@RequiredArgsConstructor
public class TravelerStyleService {
	private final TravelerStylesRepository travelerStylesRepository;
	private final UserTravelerStylesRepository userTravelerStylesRepository;
    private final UserTravelerStyleMapper mapper;
	private final EntityManager em;

	@Cacheable(value = STYLES_CACHE_NAME, key = TRAVELER_STYLE_CACHE_KEY)
	public List<TravelerStyles> getAllTravelerStyles() {
		return travelerStylesRepository.findAllByOrderByIdAsc();
	}

	public List<ResponseUserTravelerStyle> getUserTravelStyles(String providerId) {
		return userTravelerStylesRepository.findAllByUser_ProviderId(providerId).stream()
				.map(mapper::toResponseTravelerStyleDto)
				.toList();
	}

	public List<ResponseUserTravelerStyle> saveUserTravelStyles(RequestUserTravelStyle dto, String providerId) {
		List<UserTravelerStyles> entityList = dto.travelStyleId().stream()
				.map(id -> {
					Users userE = em.getReference(Users.class, providerId);
					TravelerStyles stylesE = em.getReference(TravelerStyles.class, id);
					return UserTravelerStyles.of(userE, stylesE);
				})
				.toList();
		return userTravelerStylesRepository.saveAllAndFlush(entityList).stream()
				.map(mapper::toResponseTravelerStyleDto)
				.toList();
	}

	public void deleteUserTravelStyles(RequestUserTravelStyle dto, String providerId){
		List<UserTravelerStylesId> idList = dto.travelStyleId().stream()
				.map(id -> new UserTravelerStylesId(providerId, id))
				.toList();
		try {
			userTravelerStylesRepository.deleteAllById(idList);
		} catch (Exception e) {
			throw new GeneralException(ErrorCode.USER_STYLE_DELETE_FAILED);
		}
	}

	public List<ResponseUserTravelerStyle> updateUserTravelerStyles(RequestUserTravelStyle dto, String providerId){
		List<Integer> dbIds = userTravelerStylesRepository.findAllByUser_ProviderId(providerId).stream()
				.map(id -> id.getTravelerStyle().getId())
				.toList();

		if(dbIds.isEmpty()){
			return saveUserTravelStyles(dto, providerId);
		}
		List<UserTravelerStylesId> listToDelete = dbIds.stream()
				.filter(id -> !dto.travelStyleId().contains(id))
				.map(id -> new UserTravelerStylesId(providerId, id))
				.toList();
		List<UserTravelerStyles> listToSave = dto.travelStyleId().stream()
				.filter(id -> !dbIds.contains(id))
				.map(id -> {
					Users userE = em.getReference(Users.class, providerId);
					TravelerStyles stylesE = em.getReference(TravelerStyles.class, id);
					return UserTravelerStyles.of(userE, stylesE);
				})
				.toList();
		try{
			userTravelerStylesRepository.deleteAllById(listToDelete);
			return userTravelerStylesRepository.saveAllAndFlush(listToSave).stream()
					.map(mapper::toResponseTravelerStyleDto)
					.toList();
		} catch (Exception e) {
			throw new GeneralException(ErrorCode.USER_STYLE_UPDATE_FAILED);
		}
	}
}
