package com.tripapp.backend.shared.exception;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * Maps to a Validation error map. Validation exceptions can be thrown multiple amounts. This object will help us to map to a JSON.
 */
@Data
@AllArgsConstructor
public class ValidationErrors {
	private String field;
	private Object rejectedValue;
	private String message;
}
