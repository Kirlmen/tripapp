package com.tripapp.backend.auth;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

@Getter@Setter@AllArgsConstructor
public class RefreshTokenResult {
	private RefreshTokenDto hashedTokenDto;
	private String newToken;
}
