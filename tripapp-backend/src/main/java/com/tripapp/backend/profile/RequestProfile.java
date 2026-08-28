package com.tripapp.backend.profile;

import com.tripapp.backend.users.EditUserDetailsDto;
import com.tripapp.backend.users.RequestUserKnownLanguages;
import com.tripapp.backend.users.interests.RequestUserInterest;
import com.tripapp.backend.users.styles.traveler.RequestUserTravelStyle;

import java.util.List;

public record RequestProfile(
		EditUserDetailsDto usersDto,
		List<RequestCountryCodes> countries,
		RequestUserKnownLanguages knownLanguages,
		RequestUserTravelStyle travelerStyles,
		RequestUserInterest userInterest
) {
}
