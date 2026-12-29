package com.phandabiz.phandabiz_api.common;

import java.time.Instant;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {

	public record ApiError(int status, String message, Instant timestamp, Map<String, String> fieldErrors) {
	}

	@ExceptionHandler(ResourceNotFoundException.class)
	public ResponseEntity<ApiError> handleNotFound(ResourceNotFoundException ex) {
		return ResponseEntity.status(HttpStatus.NOT_FOUND)
				.body(new ApiError(404, ex.getMessage(), Instant.now(), null));
	}

	@ExceptionHandler(IllegalArgumentException.class)
	public ResponseEntity<ApiError> handleBadRequest(IllegalArgumentException ex) {
		return ResponseEntity.badRequest().body(new ApiError(400, ex.getMessage(), Instant.now(), null));
	}

	@ExceptionHandler(SecurityException.class)
	public ResponseEntity<ApiError> handleForbidden(SecurityException ex) {
		return ResponseEntity.status(HttpStatus.FORBIDDEN)
				.body(new ApiError(403, ex.getMessage(), Instant.now(), null));
	}

	@ExceptionHandler(MethodArgumentNotValidException.class)
	public ResponseEntity<ApiError> handleValidation(MethodArgumentNotValidException ex) {
		Map<String, String> errors = ex.getBindingResult().getFieldErrors().stream()
				.collect(Collectors.toMap(err -> err.getField(),
						err -> err.getDefaultMessage() != null ? err.getDefaultMessage() : "Valor inválido",
						(a, b) -> a));
		return ResponseEntity.badRequest()
				.body(new ApiError(400, "Erro de validação nos dados enviados.", Instant.now(), errors));
	}

	@ExceptionHandler(Exception.class)
	public ResponseEntity<ApiError> handleGeneric(Exception ex) {
		return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
				.body(new ApiError(500, "Erro interno do servidor.", Instant.now(), null));
	}
}
