package com.tripapp.backend.users;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Response DTO for user known languages.
 * Contains the database ID and language name.
 *
 * @param id Database ID of the user-language association
 * @param language Language name (e.g., "English", "German")
 * @author Volkan Bayrak
 */
@Schema(description = "User's known language information")
public record ResponseUserKnownLanguages(
		@Schema(description = "Database ID", example = "1")
		Integer id,

		@Schema(description = "Language name", example = "English")
		String language
) {
}

