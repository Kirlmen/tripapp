package com.tripapp.backend.users.interests;
import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "Interest information")
public record InterestDto(Integer id, String interestName, String interestDescription) {
public static InterestDto fromEntity(Interest entity) {
if (entity == null) return null;
return new InterestDto(entity.getId(), entity.getInterestName(), entity.getInterestDescription());
}
}
