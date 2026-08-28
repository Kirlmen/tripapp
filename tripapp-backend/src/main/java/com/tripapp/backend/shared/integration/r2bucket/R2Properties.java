package com.tripapp.backend.shared.integration.r2bucket;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "cloudflare.r2-public")
public record R2Properties(
		String endpoint,
		String publicBaseUrl,
		String accessKey,
		String secretKey,
		String bucketName,
		String avatars,
		String thumbnails
) {
	@ConfigurationProperties(prefix = "cloudflare.r2-public.folders")
	public record Folders(
			String avatars,
			String thumbnails
	) {}
}
