package com.tripapp.backend.profile;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

@Schema(
		description = "A Request DTO class to hold countryCodes.",
		example = """
				{
					"countryCode": "TR"
				}
					\s"""
)
public record RequestCountryCodes(
		@NotBlank(message = "Field cannot be blank or null.")
		@Size(min = 2, max = 2, message = "Size should exactly 2 char.")
		@Pattern(regexp = "^[A-Z]{2}$")
		String countryCode) {
}
