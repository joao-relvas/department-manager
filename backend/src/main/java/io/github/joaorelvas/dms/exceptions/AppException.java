package io.github.joaorelvas.dms.exceptions;

public class AppException extends RuntimeException {
	private final ErrorMessage errorMessage;

	public AppException(ErrorMessage errorMessage) {
		super(errorMessage.getLabel());
		this.errorMessage = errorMessage;
	}

	public AppException(ErrorMessage errorMessage, Object value) {
		super(String.format(errorMessage.getLabel(), value));
		this.errorMessage = errorMessage;
	}

	public ErrorMessage getErrorMessage() {
		return this.errorMessage;
	}

	public int getCode() {
		return this.errorMessage.getCode();
	}
}
