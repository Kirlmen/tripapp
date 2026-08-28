package com.tripapp.backend.auth;

import com.tripapp.backend.auth.security.AgeRestriction;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.annotation.Nullable;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import org.hibernate.validator.constraints.Length;

import java.time.LocalDate;

@Schema(
    name = "OnboardRequest",
    description = "Request payload for completing user onboarding process"
)
public record OnboardRequest(
                             @Schema(
                                 description = "User's full name (first and last name)",
                                 example = "John Doe",
                                 pattern = "^\\p{L}+(?:[ \\p{L}'-]+)*$",
                                 nullable = true
                             )
                             @Pattern(regexp = "^\\p{L}+(?:[ \\p{L}'-]+)*$", message = "{validation.name.invalid}")
                             @Nullable
                             String name,

                             @Schema(
                                 description = "Unique username for the user (alphanumeric characters only)",
                                 example = "johndoe123",
                                 pattern = "^[\\p{L}\\p{N}]+$",
                                 requiredMode = Schema.RequiredMode.REQUIRED
                             )
                             @NotBlank(message = "{validation.username.blank}")
                             @Pattern(regexp = "^[\\p{L}\\p{N}]+$", message = "{validation.username.format}")
                             @Length(max = 30)
                             String username,

                             @Schema(
                                 description = "User's country of residence",
                                 example = "TR",
                                 pattern = "^[A-Z]{2}$",
                                 requiredMode = Schema.RequiredMode.REQUIRED
                             )
                             @NotBlank(message = "{validation.country.blank}")
                             @Pattern(regexp = "^[A-Z]{2}$", message = "{validation.country.format}")
                             String country,

                             @Schema(
                                 description = "User's gender",
                                 example = "Male",
                                 allowableValues = {"Male", "Female"},
                                 requiredMode = Schema.RequiredMode.REQUIRED
                             )
                             @NotBlank(message = "{validation.gender.blank}")
                             @Pattern(regexp = "^(Male|Female)$", message = "{validation.gender.options}")
                             String gender,

                             @Schema(
                                 description = "User's date of birth (must be in the past and meet age restrictions (+18) )",
                                 example = "1990-05-15",
                                 format = "date",
                                 requiredMode = Schema.RequiredMode.REQUIRED
                             )
                             @Past(message = "{validation.date_of_birth.past}")
                             @AgeRestriction()
                             LocalDate dateOfBirth) {


}
