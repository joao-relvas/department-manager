package io.github.joaorelvas.dms.security;

import java.util.List;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.security")
public record SecurityProperties(
		String jwtSecret,
		long jwtTtlMinutes,
		List<String> corsOrigins,
		int maxLoginAttempts,
		long lockoutMinutes) {

	public SecurityProperties {
		if (jwtSecret == null || jwtSecret.length() < 32) {
			throw new IllegalStateException(
					"app.security.jwt-secret (JWT_SECRET) tem de ter pelo menos 32 caracteres.");
		}
		if (jwtTtlMinutes <= 0) jwtTtlMinutes = 480;
		if (maxLoginAttempts <= 0) maxLoginAttempts = 5;
		if (lockoutMinutes <= 0) lockoutMinutes = 5;
		corsOrigins = corsOrigins == null ? List.of() : corsOrigins;
	}
}
