package io.github.joaorelvas.dms.exceptions;

import java.time.LocalDateTime;

import com.fasterxml.jackson.annotation.JsonFormat;

public record AppExceptionDto(
		@JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime timestamp,
		String message,
		int code) {

	public AppExceptionDto(String message, int code) {
		this(LocalDateTime.now(), message, code);
	}
}
