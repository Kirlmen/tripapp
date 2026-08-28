package com.tripapp.backend.auth;

class RefreshTokenMapper {

	public static RefreshToken mapToRefreshToken(RefreshTokenDto refreshTokenDto, RefreshToken refreshToken){
		refreshToken.setTokenHash(refreshTokenDto.getTokenHash());
		refreshToken.setProviderId(refreshTokenDto.getProviderId());
		refreshToken.setIssuedAt(refreshTokenDto.getIssuedAt());
		refreshToken.setLastUsedAt(refreshTokenDto.getLastUsedAt());
		refreshToken.setExpiresAt(refreshTokenDto.getExpiresAt());
		refreshToken.setRevoked(refreshTokenDto.getRevoked());
		refreshToken.setReplacedBy(refreshTokenDto.getReplacedBy());
		refreshToken.setIpAddress(refreshTokenDto.getIpAddress());
		refreshToken.setUserAgent(refreshTokenDto.getUserAgent());
		refreshToken.setMetadata(refreshTokenDto.getMetadata());
		refreshToken.setIsCurrent(refreshTokenDto.getIsCurrent());
		return refreshToken;
	}

	public static RefreshTokenDto mapToRefreshTokenDto(RefreshToken refreshToken, RefreshTokenDto refreshTokenDto){
		refreshTokenDto.setId(refreshToken.getId());
		refreshTokenDto.setTokenHash(refreshToken.getTokenHash());
		refreshTokenDto.setProviderId(refreshToken.getProviderId());
		refreshTokenDto.setIssuedAt(refreshToken.getIssuedAt());
		refreshTokenDto.setLastUsedAt(refreshToken.getLastUsedAt());
		refreshTokenDto.setExpiresAt(refreshToken.getExpiresAt());
		refreshTokenDto.setRevoked(refreshToken.getRevoked());
		refreshTokenDto.setReplacedBy(refreshToken.getReplacedBy());
		refreshTokenDto.setIpAddress(refreshToken.getIpAddress());
		refreshTokenDto.setUserAgent(refreshToken.getUserAgent());
		refreshTokenDto.setMetadata(refreshToken.getMetadata());
		refreshTokenDto.setIsCurrent(refreshToken.getIsCurrent());
		return refreshTokenDto;
	}
}
