package com.tripapp.backend.profile;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.tripapp.backend.trips.ResponseTrips;
import com.tripapp.backend.users.ResponseUserKnownLanguages;
import com.tripapp.backend.users.interests.ResponseUserInterest;
import com.tripapp.backend.users.styles.traveler.ResponseUserTravelerStyle;

import java.util.List;

/**
 * Response DTO for viewing other users' public profile data.
 * <p>
 * This record is returned when viewing profiles of other users.
 * It excludes sensitive information like email addresses.
 * </p>
 *
 * @param usersDto     The public user details (username, country, gender, etc.) WITHOUT email
 * @param visitedCountryCodes List of ISO country codes representing countries the user has visited
 * @param tripsList Public trip details belonging to the user
 * @param avatarUrl URL to the user's avatar image
 * @param knownLanguages Languages the user speaks
 * @param travelerStyles Travel style preferences of the user
 * @param interestList User's interests
 *
 * @see ProfileController
 * @see ResponsePublicUserDto
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ResponsePublicProfile(
		ResponsePublicUserDto usersDto,
		List<String> visitedCountryCodes,
		List<ResponseTrips> tripsList,
		String avatarUrl,
		List<ResponseUserKnownLanguages> knownLanguages,
		List<ResponseUserTravelerStyle> travelerStyles,
		List<ResponseUserInterest> interestList
) {
	public ResponsePublicProfile(ResponsePublicUserDto usersDto, List<String> visitedCountryCodes, List<ResponseUserKnownLanguages> knownLanguages, List<ResponseUserTravelerStyle> travelerStyles, List<ResponseUserInterest> interestList) {
		this(usersDto, visitedCountryCodes, List.of(), "", knownLanguages, travelerStyles, interestList);
	}
}

