package com.tripapp.backend.shared.integration.r2bucket;

import com.tripapp.backend.shared.exception.ErrorCode;
import com.tripapp.backend.shared.exception.GeneralException;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.UnsupportedMediaTypeStatusException;
import software.amazon.awssdk.awscore.exception.AwsServiceException;
import software.amazon.awssdk.core.exception.SdkClientException;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.HeadObjectRequest;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.PresignedPutObjectRequest;
import software.amazon.awssdk.services.s3.presigner.model.PutObjectPresignRequest;

import java.time.Duration;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Service for handling avatar operations with Cloudflare R2 storage.
 * Provides presigned URL generation for secure client-side uploads,
 * file existence verification, and deletion operations.
 * This service only handles R2 storage operations and does not interact with the database.
 *
 * @author Volkan Bayrak
 */
@Service
@RequiredArgsConstructor
public class R2Service {
	private static final Set<String> ALLOWED_EXTENSIONS = Set.of("jpg", "jpeg", "png", "webp");

	private final S3Presigner r2Presigner;
	private final S3Client s3Client;

	@Value("${cloudflare.r2-public.bucket-name}")
	String bucketName;
	@Value("${cloudflare.r2-public.public-base-url}")
	String publicBaseUrl;

	/**
	 * Generates a presigned URL for uploading a user's avatar to R2 storage.
	 * The presigned URL is valid for 1 minute and allows direct upload from the client.
	 * This method only handles R2 operations - it does not interact with the database.
	 *
	 * @param providerId   the unique provider ID of the user
	 * @param originalName the original filename with extension
	 * @return a PresignedUploadResponse containing both the upload URL and the final public URL
	 * @throws UnsupportedMediaTypeStatusException if the file extension or content type is not allowed
	 */
	public PresignedUploadResponse generatePresignedUrl(String providerId, String originalName) {
		String sanitizedId = providerId.replaceAll("[^a-zA-Z0-9_-]", "_");

		if (originalName == null || originalName.isBlank())
			throw new UnsupportedMediaTypeStatusException("Filename is missing");

		String extension = getFileExtension(originalName);
		if (!ALLOWED_EXTENSIONS.contains(extension))
			throw new UnsupportedMediaTypeStatusException("Invalid file extension: " + extension);
		String contentType = switch (extension) {
			case "png" -> "image/png";
			case "jpg", "jpeg" -> "image/jpeg";
			case "webp" -> "image/webp";
			default -> throw new IllegalStateException("Unexpected value: " + extension);
		};

		String objectKey = "avatars/" + sanitizedId + "." + extension;

		PutObjectRequest putRequest = PutObjectRequest.builder()
				.bucket(bucketName)
				.key(objectKey)
				.contentType(contentType)
				.build();

		PutObjectPresignRequest putPresign = PutObjectPresignRequest.builder()
				.putObjectRequest(putRequest)
				.signatureDuration(Duration.ofMinutes(1))
				.build();

		PresignedPutObjectRequest presigned = r2Presigner.presignPutObject(putPresign);

		return new PresignedUploadResponse(
				presigned.url().toString(),
				publicBaseUrl + "/" + objectKey
		);
	}

	/**
	 * Deletes an avatar file from R2 storage.
	 *
	 * @param publicUrl the public URL of the avatar to delete
	 */
	@Transactional
	public void deleteAvatar(String publicUrl) {
		DeleteObjectRequest deleteObjectRequest = DeleteObjectRequest.builder()
				.bucket(bucketName)
				.key(getObjectKey(publicUrl))
				.build();
		s3Client.deleteObject(deleteObjectRequest);
	}

	/**
	 * Verifies that an avatar file exists in R2 storage.
	 *
	 * @param providerId the unique provider ID of the user
	 * @param publicUrl the public URL to verify
	 * @return true if the object exists and the URL is valid
	 * @throws IllegalArgumentException if the URL format is invalid or the object doesn't exist in R2
	 */
	public boolean verifyAvatarExists(String providerId, String publicUrl) {
		String sanitizedId = providerId.replaceAll("[^a-zA-Z0-9_-]", "_");
		String extensionsPattern = String.join("|", ALLOWED_EXTENSIONS);
		String urlPattern = "^" + Pattern.quote(publicBaseUrl) + "/avatars/" + sanitizedId + "\\.(" + extensionsPattern + ")$";

		if (!publicUrl.matches(urlPattern)) {
			throw new IllegalArgumentException("Invalid avatar URL format");
		}

		HeadObjectRequest request = HeadObjectRequest.builder()
				.bucket(bucketName)
				.key(getObjectKey(publicUrl))
				.build();

		try {
			s3Client.headObject(request);
			return true;
		} catch (NoSuchKeyException e){
			throw new IllegalArgumentException("Avatar file not found in R2 storage", e);
		}
		catch (AwsServiceException | SdkClientException e) {
			throw new RuntimeException("Failed to verify avatar in R2 storage", e);
		}
	}

	/**
	 * Extracts and validates the file extension from a filename.
	 *
	 * @param filename the filename to extract the extension from
	 * @return the lowercase file extension without the dot
	 * @throws IllegalArgumentException if the filename has no extension or an invalid format
	 */
	private String getFileExtension(String filename) {
		int idx = filename.lastIndexOf(".");
		if (idx < 0 || idx == filename.length() - 1) {
			throw new IllegalArgumentException("Invalid file extension in filename: " + filename);
		}
		return filename.substring(idx + 1).toLowerCase();
	}

	private String getObjectKey(String publicUrl) {
		int idx = publicUrl.indexOf("avatars/");
		if (idx < 0) {
			throw new GeneralException(ErrorCode.STORAGE_OBJECT_KEY_INVALID);
		}
		return publicUrl.substring(idx);
	}

	/**
	 * Response DTO containing presigned upload URL and final public URL for avatar.
	 */
	@Schema(description = "Response containing presigned upload URL and final public URL for avatar")
	public record PresignedUploadResponse(
			@Schema(description = "Presigned URL for uploading the avatar (valid for 1 minute)",
					example = "https://example.r2.cloudflarestorage.com/avatars/user123.jpg?X-Amz-Algorithm=...")
			String uploadUrl,

			@Schema(description = "Public URL where the avatar will be accessible after upload",
					example = "https://pub-example.r2.dev/avatars/user123.jpg")
			String publicUrl
	) {}
}
