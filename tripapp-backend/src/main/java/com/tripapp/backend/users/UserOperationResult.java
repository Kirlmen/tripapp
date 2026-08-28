package com.tripapp.backend.users;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

/**
 * Carries the result of the user register/login with a DTO class and a Boolean defines if the user is new or not.
 */
@Getter@Setter@AllArgsConstructor
public class UserOperationResult {
	private UsersDto userDto;
	private boolean isNewUser;
}
