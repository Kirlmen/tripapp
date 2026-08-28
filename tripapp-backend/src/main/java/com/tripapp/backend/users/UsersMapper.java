package com.tripapp.backend.users;

import com.tripapp.backend.matching.UserMatchingDto;
import com.tripapp.backend.profile.ResponsePublicUserDto;
import com.tripapp.backend.users.interests.InterestDto;
import com.tripapp.backend.users.interests.UserInterestAssignment;
import com.tripapp.backend.users.styles.traveler.TravelerStyleDto;
import com.tripapp.backend.users.styles.traveler.UserTravelerStyles;
import org.mapstruct.*;

import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Mapper(componentModel = "spring")
public interface UsersMapper {

	/**
	 * Maps UsersDto to Users entity, updating the target entity.
	 * @param usersDto Source DTO
	 * @param users Target entity to update
	 * @return Updated Users entity
	 */
	@BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
	@Mapping(target = "userRoleId", source = "authority.id")
	@Mapping(target = "createdAt", ignore = true)
	@Mapping(target = "updatedAt", ignore = true)
	@Mapping(target = "lastLogin", ignore = true)
	@Mapping(target = "avatarUrl", ignore = true)
	@Mapping(target = "userTravelerStyles", ignore = true)
	@Mapping(target = "userKnownLanguages", ignore = true)
	@Mapping(target = "userInterestAssignments", ignore = true)
	@Mapping(target = "trips", ignore = true)
	@Mapping(target = "visitedCountries", ignore = true)
	@Mapping(target = "instagramUsername", ignore = true)
	@Mapping(target = "tiktokUsername", ignore = true)
	@Mapping(target = "aboutMe", ignore = true)
	Users mapToUsers(UsersDto usersDto, @MappingTarget Users users);

	/**
	 * Maps EditUserDetailsDto to itself (identity mapping).
	 * This method maintains backward compatibility with the original mapper.
	 * @param usersDto Source DTO
	 * @return Same DTO
	 */
	default EditUserDetailsDto mapToEditUserDetailsDto(EditUserDetailsDto usersDto) {
		return usersDto;
	}

	/**
	 * Maps Users entity to UsersDto, with optional Authority.
	 * @param users Source entity
	 * @param authority Optional authority to include
	 * @return UsersDto
	 */
	UsersDto mapToUsersDto(Users users, @Context Authority authority);

	ResponseUserPreviewProfile mapToFriendListUserProfile(Users users);

	@AfterMapping
	default void setAuthority(@MappingTarget UsersDto usersDto, @Context Authority authority) {
		if (authority != null) {
			usersDto.setAuthority(authority);
		}
	}

	/**
	 * Maps Users entity to PublicUserDto.
	 * @param users Source entity
	 * @return PublicUserDto
	 */
	@Mapping(target = "socialsDto", expression = "java(new SocialsDto(users.getInstagramUsername(), users.getTiktokUsername()))")
	@Mapping(target = "travelerStyles", source = "userTravelerStyles")
	@Mapping(target = "knownLanguages", source = "userKnownLanguages")
	@Mapping(target = "interests", source = "userInterestAssignments")
	PublicUserDto mapToPublicUserDto(Users users);

	/**
	 * Maps Users entity to ResponsePublicUserDto.
	 * @param users Source entity
	 * @return ResponsePublicUserDto
	 */
	@Mapping(target = "socialsDto", expression = "java(new SocialsDto(users.getInstagramUsername(), users.getTiktokUsername()))")
	@Mapping(target = "travelerStyles", source = "userTravelerStyles")
	@Mapping(target = "knownLanguages", source = "userKnownLanguages")
	@Mapping(target = "interests", source = "userInterestAssignments")
	ResponsePublicUserDto mapToResponsePublicUserDto(Users users);

	/**
	 * Maps a Users entity to UserMatchingDto for matching/recommendation results.
	 * Extracts traveler styles and known languages from the user's collections.
	 *
	 * @param users The user entity to map
	 * @return UserMatchingDto containing user profile with travel preferences
	 */
	@Mapping(target = "socialsDto", expression = "java(new SocialsDto(users.getInstagramUsername(), users.getTiktokUsername()))")
	@Mapping(target = "travelerStyles", expression = "java(mapTravelerStylesToNames(users.getUserTravelerStyles()))")
	@Mapping(target = "knownLanguages", expression = "java(mapKnownLanguagesToStrings(users.getUserKnownLanguages()))")
	UserMatchingDto mapToUserMatchingDto(Users users);

	/**
	 * Helper method to convert UserTravelerStyles entities to names.
	 *
	 * @param userTravelerStyles Set of UserTravelerStyles entities
	 * @return List of traveler style names
	 */
	default List<String> mapTravelerStylesToNames(Set<UserTravelerStyles> userTravelerStyles) {
		if (userTravelerStyles == null) return null;
		return userTravelerStyles.stream()
				.map(uts -> uts.getTravelerStyle().getName())
				.toList();
	}

	/**
	 * Helper method to convert UserKnownLanguages entities to language strings.
	 *
	 * @param userKnownLanguages Set of UserKnownLanguages entities
	 * @return List of language strings
	 */
	default List<String> mapKnownLanguagesToStrings(Set<UserKnownLanguages> userKnownLanguages) {
		if (userKnownLanguages == null) return null;
		return userKnownLanguages.stream()
				.map(UserKnownLanguages::getLanguages)
				.toList();
	}

	/**
	 * Helper method to convert UserTravelerStyles entities to TravelerStyleDto.
	 * Extracts only the TravelerStyle information, not the user association.
	 *
	 * @param userTravelerStyles Set of UserTravelerStyles entities
	 * @return Set of TravelerStyleDto
	 */
	default Set<TravelerStyleDto> mapTravelerStylesToDtos(Set<UserTravelerStyles> userTravelerStyles) {
		if (userTravelerStyles == null) return null;
		return userTravelerStyles.stream()
				.map(uts -> TravelerStyleDto.fromEntity(uts.getTravelerStyle()))
				.filter(Objects::nonNull)
				.collect(Collectors.toSet());
	}

	/**
	 * Helper method to convert UserKnownLanguages entities to UserKnownLanguageDto.
	 *
	 * @param userKnownLanguages Set of UserKnownLanguages entities
	 * @return Set of UserKnownLanguageDto
	 */
	default Set<UserKnownLanguageDto> mapKnownLanguagesToDtos(Set<UserKnownLanguages> userKnownLanguages) {
		if (userKnownLanguages == null) return null;
		return userKnownLanguages.stream()
				.map(UserKnownLanguageDto::fromEntity)
				.filter(Objects::nonNull)
				.collect(Collectors.toSet());
	}

	/**
	 * Helper method to convert UserInterestAssignment entities to InterestDto.
	 * Extracts only the Interest information, not the user association.
	 *
	 * @param userInterestAssignments Set of UserInterestAssignment entities
	 * @return Set of InterestDto
	 */
	default Set<InterestDto> mapInterestsToDtos(Set<UserInterestAssignment> userInterestAssignments) {
		if (userInterestAssignments == null) return null;
		return userInterestAssignments.stream()
				.map(uia -> InterestDto.fromEntity(uia.getInterest()))
				.filter(Objects::nonNull)
				.collect(Collectors.toSet());
	}

	// MapStruct will automatically use these helper methods for collection mapping
	default TravelerStyleDto mapUserTravelerStyleToDto(UserTravelerStyles userTravelerStyle) {
		if (userTravelerStyle == null) return null;
		return TravelerStyleDto.fromEntity(userTravelerStyle.getTravelerStyle());
	}

	default UserKnownLanguageDto mapUserKnownLanguageToDto(UserKnownLanguages userKnownLanguage) {
		if (userKnownLanguage == null) return null;
		return UserKnownLanguageDto.fromEntity(userKnownLanguage);
	}

	default InterestDto mapUserInterestAssignmentToDto(UserInterestAssignment userInterestAssignment) {
		if (userInterestAssignment == null) return null;
		return InterestDto.fromEntity(userInterestAssignment.getInterest());
	}
}
