package io.github.joaorelvas.dms.exceptions;

import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartException;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpRequestMethodNotSupportedException;

/**
 * Converte exceções em respostas JSON consistentes, sem expor detalhes internos
 * (stack traces, mensagens SQL) ao cliente.
 */
@RestControllerAdvice
public class CustomExceptionHandler {
	private static final Logger logger = LoggerFactory.getLogger(CustomExceptionHandler.class);

	@ExceptionHandler(AppException.class)
	public ResponseEntity<AppExceptionDto> handleAppException(AppException e) {
		HttpStatus status = e.getErrorMessage().getStatus();
		if (status.is5xxServerError()) {
			logger.error(e.getMessage(), e);
		} else {
			logger.debug("{}: {}", status, e.getMessage());
		}
		return ResponseEntity.status(status).body(new AppExceptionDto(e.getMessage(), e.getCode()));
	}

	@ExceptionHandler({ AccessDeniedException.class })
	public ResponseEntity<AppExceptionDto> handleAccessDenied(Exception e) {
		return error(ErrorMessage.ACCESS_DENIED);
	}

	@ExceptionHandler(MethodArgumentNotValidException.class)
	public ResponseEntity<AppExceptionDto> handleValidation(MethodArgumentNotValidException e) {
		String msg = e.getBindingResult().getFieldErrors().stream()
				.map(f -> f.getField() + ": " + f.getDefaultMessage())
				.collect(Collectors.joining("; "));
		return ResponseEntity.badRequest().body(new AppExceptionDto(msg, ErrorMessage.INVALID_REQUEST.getCode()));
	}

	@ExceptionHandler({ HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class,
			MissingServletRequestParameterException.class, MultipartException.class })
	public ResponseEntity<AppExceptionDto> handleBadRequest(Exception e) {
		if (e instanceof MaxUploadSizeExceededException) {
			return ResponseEntity.status(HttpStatus.PAYLOAD_TOO_LARGE)
					.body(new AppExceptionDto("O ficheiro excede o tamanho máximo permitido.", ErrorMessage.INVALID_FILE.getCode()));
		}
		return ResponseEntity.badRequest()
				.body(new AppExceptionDto("Pedido inválido.", ErrorMessage.INVALID_REQUEST.getCode()));
	}

	@ExceptionHandler(DataIntegrityViolationException.class)
	public ResponseEntity<AppExceptionDto> handleIntegrity(DataIntegrityViolationException e) {
		logger.warn("Violação de integridade: {}", e.getMostSpecificCause().getMessage());
		return ResponseEntity.status(HttpStatus.CONFLICT).body(new AppExceptionDto(
				"A operação viola uma restrição de dados (registo duplicado ou ainda em uso).",
				ErrorMessage.CONFLICT.getCode()));
	}

	@ExceptionHandler(NoResourceFoundException.class)
	public ResponseEntity<AppExceptionDto> handleNotFound(NoResourceFoundException e) {
		return ResponseEntity.status(HttpStatus.NOT_FOUND).body(new AppExceptionDto("Recurso não encontrado.", 404));
	}

	@ExceptionHandler(HttpRequestMethodNotSupportedException.class)
	public ResponseEntity<AppExceptionDto> handleMethod(HttpRequestMethodNotSupportedException e) {
		return ResponseEntity.status(HttpStatus.METHOD_NOT_ALLOWED).body(new AppExceptionDto("Método não suportado.", 405));
	}

	@ExceptionHandler(Exception.class)
	public ResponseEntity<AppExceptionDto> handleUnexpected(Exception e) {
		logger.error("Erro inesperado", e);
		return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
				.body(new AppExceptionDto("Ocorreu um erro inesperado. Tente novamente.", 500));
	}

	private ResponseEntity<AppExceptionDto> error(ErrorMessage m) {
		return ResponseEntity.status(m.getStatus()).body(new AppExceptionDto(m.getLabel(), m.getCode()));
	}
}
