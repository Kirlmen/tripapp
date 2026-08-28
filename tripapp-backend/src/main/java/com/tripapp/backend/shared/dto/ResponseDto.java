package com.tripapp.backend.shared.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Data;

@Data
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ResponseDto {

	String statusMsg;
	String statusCode;

	public ResponseDto(String statusMsg, String statusCode) {
		this.statusCode = statusCode;
		this.statusMsg = statusMsg;
	}

}
