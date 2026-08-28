package com.tripapp.backend.users;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.tripapp.backend.trips.ResponseTrips;
import com.tripapp.backend.users.interests.ResponseUserInterest;
import com.tripapp.backend.users.styles.traveler.ResponseUserTravelerStyle;

import java.util.List;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record ResponseEditProfile(
		EditUserDetailsDto usersDto,
		List<String> visitedCountryCodes,
		List<ResponseTrips> tripsList,
		String avatarUrl,
		List<ResponseUserKnownLanguages> knownLanguages,
		List<ResponseUserTravelerStyle> travelerStyles,
		List<ResponseUserInterest> interestList
) {
	public ResponseEditProfile(EditUserDetailsDto usersDto, List<String> visitedCountryCodes, List<ResponseUserKnownLanguages> knownLanguages, List<ResponseUserTravelerStyle> travelerStyles, List<ResponseUserInterest> interestList) {
		this(usersDto, visitedCountryCodes, List.of(), "", knownLanguages, travelerStyles, interestList);
	}
}
