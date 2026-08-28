package com.tripapp.backend.profile;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.tripapp.backend.trips.ResponseTrips;
import com.tripapp.backend.users.PublicUserDto;
import com.tripapp.backend.users.ResponseUserKnownLanguages;
import com.tripapp.backend.users.interests.ResponseUserInterest;
import com.tripapp.backend.users.styles.traveler.ResponseUserTravelerStyle;

import java.util.List;

/**
 * Response DTO that encapsulates user profile data.
 * <p>
 * This record is returned by the Profile API endpoints to provide complete profile information
 * </p>
 *
 * @param usersDto     The public user details (e.g., username, profile picture, email)
 * @param visitedCountryCodes List of ISO country codes (3-letter format) representing countries
 *                     the user has visited or marked as visited
 * @param tripsList Public trip details belong to the given user with countryCode, city, startDate, endDate, status
 *
 * @see ProfileController
 * @see PublicUserDto
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ResponseProfile(
		PublicUserDto usersDto,
		List<String> visitedCountryCodes,
		List<ResponseTrips> tripsList,
		String avatarUrl,
		List<ResponseUserKnownLanguages> knownLanguages,
		List<ResponseUserTravelerStyle> travelerStyles,
		List<ResponseUserInterest> interestList
){
	public ResponseProfile(PublicUserDto usersDto, List<String> visitedCountryCodes, List<ResponseUserKnownLanguages> knownLanguages, List<ResponseUserTravelerStyle> travelerStyles, List<ResponseUserInterest> interestList) {
		this(usersDto, visitedCountryCodes, List.of(), "", knownLanguages, travelerStyles, interestList);
	}
}
