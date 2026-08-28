package com.tripapp.backend.auth;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Pattern;

@Schema(
    name = "RequestUserInfo",
    description = "User information provided during Apple Sign-In authentication"
)
public record RequestUserInfo(
		@Schema(
		    description = "User's full name (first and last name)",
		    example = "John Doe",
		    pattern = "^\\p{L}+(?:[ \\p{L}'-]+)*$",
		    nullable = true
		)
		@Pattern(regexp = "^\\p{L}+(?:[ \\p{L}'-]+)*$", message = "Invalid name format (null allowed; cannot be empty or whitespace)")
		String name,

		@Schema(
		    description = "User's email address",
		    example = "john.doe@example.com",
		    format = "email",
		    nullable = true
		)
		@Email(message = "Invalid email format.")
		String email) {
}
