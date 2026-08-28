package com.tripapp.backend.users;
import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "Language that a user knows")
public record UserKnownLanguageDto(Integer id, String language) {
public static UserKnownLanguageDto fromEntity(UserKnownLanguages entity) {
if (entity == null) return null;
return new UserKnownLanguageDto(entity.getId(), entity.getLanguages());
}
}
