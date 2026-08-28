package com.tripapp.backend.auth;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.ECDSASigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import com.tripapp.backend.auth.exceptions.AccessTokenGenerationException;
import com.tripapp.backend.auth.exceptions.AuthProviderException;
import com.tripapp.backend.auth.exceptions.RefreshTokenException;
import com.tripapp.backend.auth.exceptions.RefreshTokenGenerationException;
import com.tripapp.backend.shared.constants.EnvConstants;
import com.tripapp.backend.shared.exception.ErrorCode;
import com.tripapp.backend.shared.exception.GeneralException;
import com.tripapp.backend.users.UsersDto;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.web.authentication.WebAuthenticationDetails;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.*;
import java.security.interfaces.ECPrivateKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
import java.util.*;

/**
 * TokenService class has the business logic of Access Token, Refresh Token, Apple's JWT Secret Token generations.
 *
 * @author Volkan Bayrak
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class TokenService {

	private static final SecureRandom secureRandom = new SecureRandom();
	private static final Base64.Encoder base64Encoder = Base64.getUrlEncoder().withoutPadding();
	private final JwtEncoder encoder;
	private final Environment env;
	private final RefreshTokenRepository refreshTokenRepository;
	private Boolean isValidated = false;
	@Value("${provider.apple.id}")
	private String envProperty;

	/**
	 * @param originalString plain text UUID as String. {@link #generateUUID()} is used for generating one.
	 * @return Hashed refresh token as byte[] array. Used for storing in DB.
	 */
	public static byte[] generateSHA256Hash(String originalString) {
		MessageDigest digest = null;
		try {
			digest = MessageDigest.getInstance(AuthConstants.SHA_256);
		} catch (NoSuchAlgorithmException e) {
			throw new RefreshTokenGenerationException(ErrorCode.REFRESH_TOKEN_GENERATION_FAILED, e.getMessage());
		}
		return digest.digest(originalString.getBytes(StandardCharsets.UTF_8));
	}

	/**
	 * @return a new 32-byte UUID in String.
	 */
	public static String generateUUID() {
		byte[] randomBytes = new byte[32];
		secureRandom.nextBytes(randomBytes);
		return base64Encoder.encodeToString(randomBytes);
	}

	/**
	 * Generates a JWT access token for the provided user data.
	 *
	 * @param usersDto Data transfer object containing user information including provider ID, authority, and role details.
	 * @return A JWT access token value as a string.
	 * @throws AccessTokenGenerationException If the authority is null or required claims such as name or role name are empty.
	 */
	public String generateAccessToken(UsersDto usersDto) {

		JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
		JwtClaimsSet.Builder claimsBuilder = JwtClaimsSet.builder()
				.subject(usersDto.getProviderId())
				.issuedAt(Instant.now())
				.expiresAt(Instant.now().plus(AuthConstants.ACCESS_TOKEN_EXPIRATION_MINUTES, ChronoUnit.MINUTES))
				.issuer(AuthConstants.TRIPAPP_BACKEND)
				.audience(List.of(AuthConstants.TRIPAPP_BACKEND));


		if (usersDto.getAuthority() != null) {
			if (usersDto.getName().isEmpty() || usersDto.getAuthority().getRoleName().isEmpty()) {
				throw new AccessTokenGenerationException(ErrorCode.ACCESS_TOKEN_GENERATION_FAILED, "claimsBuilder");
			}
			claimsBuilder
					.claim(AuthConstants.ROLE_CLAIM_KEY, usersDto.getAuthority().getRoleName())
					.claim(AuthConstants.NAME_CLAIM_KEY, usersDto.getName());
		} else {
			throw new AccessTokenGenerationException(ErrorCode.ACCESS_TOKEN_AUTHORITY_NULL, "authority is null.");
		}

		JwtClaimsSet claimsSet = claimsBuilder.build();
		return encoder.encode(JwtEncoderParameters.from(header, claimsSet)).getTokenValue();
	}

	/**
	 * Generates a new refresh token, hashes it using SHA-256, and persists it in the system
	 * associated with the specified provider ID.
	 *
	 * @param providerId User's unique provider id from the {@linkplain com.tripapp.backend.users.UserOperationResult} class
	 *                   that carries the result data of the registered user.
	 * @return a {@link RefreshTokenResult} object contains generated Token's hashed version to save in a database. And the
	 * string raw version for the frontend device to use it.
	 */
	@Transactional
	public RefreshTokenResult generateRefreshToken(String providerId) {
		String refreshToken = generateUUID();
		byte[] hashedToken = generateSHA256Hash(refreshToken);
		RefreshTokenDto savedToken = persistRefreshToken(hashedToken, providerId);
		return new RefreshTokenResult(savedToken, refreshToken);
	}

	/**
	 * Generates an Apple client secret as a signed JWT (JSON Web Token) using Apple's prescribed standards.
	 * This method retrieves necessary environment variables, processes them, and creates a signed JWT
	 * containing claims essential for Apple OAuth authentication.
	 *
	 * @return A signed JWT string serving as the Apple client secret, used for authenticating with Apple's identity service.
	 * @throws IllegalStateException if requisite environment variables are not properly configured or missing.
	 * @throws AuthProviderException if any error occurs during JWT generation, signing, or processing.
	 */
	public String generateAppleClientSecret() {
		try {
			String keyContent = env.getProperty(EnvConstants.APPLE_JWT_SECRET);
			if (keyContent == null || keyContent.isEmpty()) {
				throw new GeneralException(ErrorCode.TOKEN_APPLE_SECRET_NOT_CONFIGURED);
			}

			keyContent = keyContent
					.replace("-----BEGIN PRIVATE KEY-----", "")
					.replace("-----END PRIVATE KEY-----", "")
					.replaceAll("\\s+", "");

			byte[] keyBytes = Base64.getDecoder().decode(keyContent);
			PKCS8EncodedKeySpec keySpec = new PKCS8EncodedKeySpec(keyBytes);
			KeyFactory keyFactory = KeyFactory.getInstance("EC");
			PrivateKey privateKey = keyFactory.generatePrivate(keySpec);

			String teamId = env.getProperty(EnvConstants.APPLE_TEAMID);
			String clientId = Optional.of(envProperty).orElseThrow(
					() -> new AuthProviderException(ErrorCode.AUTH_PROVIDER_ERROR, "Apple secret generation failed. clientId missing.")
			);
			JWTClaimsSet claimsSet = new JWTClaimsSet.Builder()
					.issuer(teamId)
					.issueTime(Date.from(Instant.now()))
					.expirationTime(Date.from(Instant.now().plus(AuthConstants.APPLE_JWT_EXP_AMOUNT, ChronoUnit.MINUTES)))
					.audience("https://appleid.apple.com")
					.subject(clientId)
					.build();

			JWSHeader header = new JWSHeader.Builder(JWSAlgorithm.ES256)
					.keyID(env.getProperty(EnvConstants.APPLE_KEY_ID))
					.build();

			SignedJWT signedJWT = new SignedJWT(header, claimsSet);
			signedJWT.sign(new ECDSASigner((ECPrivateKey) privateKey));
			log.info("APPLE JWT: [{}]", signedJWT.serialize());
			return signedJWT.serialize();
		} catch (Exception e) {
			throw new AuthProviderException(ErrorCode.AUTH_PROVIDER_ERROR, e.getMessage());
		}

	}


	/**
	 * Persists a refresh token by invalidating all existing refresh tokens for the specified provider
	 * and creating a new one with the provided hashed token and provider ID.
	 *
	 * @param hashedToken the hashed representation of the refresh token to be persisted
	 * @param providerId user's unique id given by the provider.
	 * @return a {@code RefreshTokenDto} containing the details of the newly persisted refresh token
	 */
	public RefreshTokenDto persistRefreshToken(byte[] hashedToken, String providerId) {

		WebAuthenticationDetails authenticationDetails = (WebAuthenticationDetails) getContext().getDetails();

		invalidateUserAllRefreshTokens(providerId);
		RefreshTokenDto refreshTokenDto = new RefreshTokenDto();
		refreshTokenDto.setTokenHash(hashedToken);
		refreshTokenDto.setIssuedAt(OffsetDateTime.now());
		refreshTokenDto.setExpiresAt(OffsetDateTime.now().plusDays(AuthConstants.REFRESH_TOKEN_EXPIRE_DAYS));
		refreshTokenDto.setProviderId(providerId);
		refreshTokenDto.setRevoked(false);
		refreshTokenDto.setIpAddress(authenticationDetails.getRemoteAddress());
		refreshTokenDto.setIsCurrent(true);
		RefreshToken savedToken = refreshTokenRepository.save(RefreshTokenMapper.mapToRefreshToken(refreshTokenDto, new RefreshToken()));
		log.info("saved token id: {}", savedToken.getId());
		return RefreshTokenMapper.mapToRefreshTokenDto(savedToken, new RefreshTokenDto());
	}

	/**
	 * Used with {@link #validateRefreshToken(String originalToken, String providerId)} method. Validated returns dto for this method.
	 * Persisting the NEW refresh token for the user.
	 *
	 * @param oldTokenDto RefreshTokenDto's token that returns from the validation method.
	 * @return the new refresh token in plain text
	 */
	@Transactional
	public String replaceRefreshToken(RefreshTokenDto oldTokenDto) {
		if (isValidated) {
			RefreshTokenResult newToken = generateRefreshToken(oldTokenDto.getProviderId());

			int updatedRows = refreshTokenRepository.setCurrentRefreshToken(
					false,
					newToken.getHashedTokenDto().getId(),
					oldTokenDto.getId()
			);

			if (updatedRows <= 0) {
				throw new RefreshTokenGenerationException(ErrorCode.REFRESH_TOKEN_GENERATION_FAILED, "update of the old refresh token failed.");
			}

			isValidated = false;
			return newToken.getNewToken();

		} else {
			throw new RefreshTokenException(ErrorCode.REFRESH_TOKEN_REPLAY, "Refresh token is not validated");
		}
	}

	/**
	 * Validates a given refresh token and ensures it meets the criteria for authenticity, expiration, and consistency.
	 *
	 * @param originalToken the plain text refresh token to be validated.
	 * @param providerId user's unique id given by the provider.
	 * @return a {@linkplain RefreshTokenDto} containing the validated token's details, including its id as uuid, hashed value, expiration, and status.
	 * @throws RefreshTokenException if the token is malformed, expired, revoked, overwritten by another token, or if the `providerId` does not match.
	 */
	public RefreshTokenDto validateRefreshToken(String originalToken, String providerId) {

		originalToken = originalToken.startsWith("trt_") ? originalToken.substring(4) : originalToken;
		providerId = providerId.startsWith("tusr_") ? providerId.substring(5) : providerId;

		byte[] hashedOldToken = generateSHA256Hash(originalToken);
		RefreshToken savedToken = refreshTokenRepository.findRefreshTokenByTokenHash(hashedOldToken).orElseThrow(
				() -> new RefreshTokenException(ErrorCode.REFRESH_TOKEN_INVALID, "Refresh token is not exists.")
		);

		if (!Objects.equals(providerId, savedToken.getProviderId())) {
			throw new RefreshTokenException(ErrorCode.REFRESH_TOKEN_INVALID, "refresh token doesn't belong to the given user:" + providerId);
		}
		if (savedToken.getExpiresAt().toEpochSecond() < OffsetDateTime.now().toEpochSecond()) {
			throw new RefreshTokenException(ErrorCode.REFRESH_TOKEN_EXPIRED);
		}
		if (savedToken.getRevoked()) {
			throw new RefreshTokenException(ErrorCode.REFRESH_TOKEN_REVOKED);
		}
		if (!savedToken.getIsCurrent()) {
			throw new RefreshTokenException(ErrorCode.REFRESH_TOKEN_REPLAY);
		}

		isValidated = true;
		return RefreshTokenMapper.mapToRefreshTokenDto(savedToken, new RefreshTokenDto());
	}

	/**
	 * Before generating a new {@link RefreshToken} for the user, this query will invalidate the previous ones in the DB.
	 * This is a sanity-check method. Updating is already Invalidating the previous singular token.
	 * @param providerId of the User to revoke previous tokens.
	 */
	public void invalidateUserAllRefreshTokens(String providerId) {
		refreshTokenRepository.invalidateAllRefreshTokensByProviderId(providerId);
	}

	/**
	 * Method used for logging and using the data of the authenticated user within runtime.
	 * @return {@link Authentication} object that has the user's data.
	 */
	private Authentication getContext() {
		return SecurityContextHolder.getContext().getAuthentication();
	}

}
