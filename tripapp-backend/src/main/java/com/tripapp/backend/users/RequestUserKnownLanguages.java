package com.tripapp.backend.users;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

/**
 * Request DTO for known languages operations (add, update, delete).
 * Contains a list of language names.
 *
 * @param languages List of language names (e.g., ["English", "German", "Spanish"])
 * @author Volkan Bayrak
 */
@Schema(description = "Request to manage user's known languages")
public record RequestUserKnownLanguages(
		@Schema(description = "List of language names", example = "[\"English\", \"German\", \"Spanish\"]")
		List<String> languages
) {
}
