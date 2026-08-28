package com.tripapp.backend.shared.dto;


import com.fasterxml.jackson.annotation.JsonInclude;
import com.tripapp.backend.shared.exception.ValidationErrors;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
@AllArgsConstructor
@Schema(name = "ErrorResponse", description = "Schema to hold error response information")
public class ErrorResponseDto {

	@Schema(description = "API path invoked by client")
	private String apiPath;

	@Schema(description = "http status representing the error happened")
	private int httpStatus;

	@Schema(description = "Error code representing the error happened")
	private String errorCode;

	@Schema(description = "Error message representing the error happened")
	private String errorMessage;

	@Schema(description = "Time representing when the error happened")
	private LocalDateTime errorTime;

	@JsonInclude(JsonInclude.Include.NON_EMPTY)
	private List<ValidationErrors> fieldErrors;

	public ErrorResponseDto(String apiPath, int httpStatus, String errorCode, String errorMessage, LocalDateTime errorTime) {
		this(apiPath, httpStatus, errorCode, errorMessage, errorTime, null);
	}
}
