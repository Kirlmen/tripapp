package com.tripapp.backend.auth.security;

import lombok.Builder;
import lombok.Data;

/**
 * Builder class for the Audit Logging.
 * @see com.tripapp.backend.auth.config.AuditLoggingFilter
 * @author Volkan Bayrak
 */
@Data
@Builder
public class AuditLogEntry {
	private String user;
	private Object roles;
	private String method;
	private String path;
	private int status;
	private String timestamp;
}
