package com.tripapp.backend.auth;

public final class AuthConstants {
	public static final String HMAC_SHA_256 = "HmacSHA256";
	public static final String SHA_256 = "SHA-256";
	public static final String JWT_HEADER_NAME = "Authorization";
	public static final String TRIPAPP_BACKEND = "tripapp-backend";
	public static final String ROLE_CLAIM_KEY = "role";
	public static final int REFRESH_TOKEN_EXPIRE_DAYS = 30; //todo: to be tested.
	public static final int IDTOKEN_CLOCKSKEW_MINUTES = 2;
	public static final int ACCESS_TOKEN_EXPIRATION_MINUTES = 15;

	//Bean constants
	public static final String APPLE_RESPONSE_CLIENT = "appleResponseClient";
	public static final String DEFAULT_ENCODER = "defaultEncoder";
	public static final String DEFAULT_JWT_DECODER = "defaultJwtDecoder";
	public static final String APPLE_JWT_DECODER = "appleJwtDecoder";
	public static final String GOOGLE_JWT_DECODER = "googleJwtDecoder";
	public static final int APPLE_JWT_EXP_AMOUNT = 10;
	public static final String CLIENT_NAME_APPLE = "Apple";
	public static final String NAME_CLAIM_KEY = "name";
	public static final String ANONYMOUS_USER_NAME = "Anonymous";
	public static final String KID_TRIPAPP = "tripapp-hmac-key";

	private AuthConstants(){}
}
