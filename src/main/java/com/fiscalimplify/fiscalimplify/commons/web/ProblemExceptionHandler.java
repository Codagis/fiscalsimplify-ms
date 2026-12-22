package com.fiscalimplify.fiscalimplify.commons.web;

import com.fiscalimplify.fiscalimplify.commons.exception.DomainRuleViolationException;
import com.fiscalimplify.fiscalimplify.commons.exception.ExternalServiceException;
import com.fiscalimplify.fiscalimplify.commons.exception.ResourceConflictException;
import com.fiscalimplify.fiscalimplify.commons.exception.ResourceNotFoundException;
import java.util.List;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * Converte as exceções das rotas novas em application/problem+json, sem expor detalhes internos.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
@RestControllerAdvice
@Slf4j
public class ProblemExceptionHandler extends ResponseEntityExceptionHandler {

	@ExceptionHandler(DomainRuleViolationException.class)
	public ProblemDetail handleDomainRule(DomainRuleViolationException exception) {
		return Problems.of(HttpStatus.UNPROCESSABLE_CONTENT, exception.getCode(), exception.getMessage());
	}

	@ExceptionHandler(ResourceNotFoundException.class)
	public ProblemDetail handleNotFound(ResourceNotFoundException exception) {
		return Problems.of(HttpStatus.NOT_FOUND, "not_found", exception.getMessage());
	}

	@ExceptionHandler(ResourceConflictException.class)
	public ProblemDetail handleConflict(ResourceConflictException exception) {
		return Problems.of(HttpStatus.CONFLICT, exception.getCode(), exception.getMessage());
	}

	@ExceptionHandler(ExternalServiceException.class)
	public ProblemDetail handleExternalService(ExternalServiceException exception) {
		log.warn("Falha em serviço externo [{}]: {}", exception.getCode(), String.valueOf(exception.getCause()));
		return Problems.of(HttpStatus.BAD_GATEWAY, exception.getCode(), exception.getMessage());
	}

	@ExceptionHandler({DataIntegrityViolationException.class, OptimisticLockingFailureException.class})
	public ProblemDetail handleConcurrentChange(RuntimeException exception) {
		log.warn("Conflito de gravação: {}", exception.getClass().getSimpleName());
		return Problems.of(HttpStatus.CONFLICT, "data_conflict", "O registro já existe ou foi alterado por outra operação.");
	}

	@ExceptionHandler(AccessDeniedException.class)
	public ProblemDetail handleAccessDenied(AccessDeniedException exception) {
		return Problems.of(HttpStatus.FORBIDDEN, "access_denied", "Você não tem permissão para esta operação.");
	}

	@ExceptionHandler(Exception.class)
	public ProblemDetail handleUnexpected(Exception exception) {
		log.error("Erro inesperado", exception);
		return Problems.of(HttpStatus.INTERNAL_SERVER_ERROR, "internal_error", "Erro interno. Informe o X-Request-Id ao suporte.");
	}

	@Override
	protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException exception,
			HttpHeaders headers, HttpStatusCode status, WebRequest request) {
		ProblemDetail problem = Problems.of(status, "validation_error", "Há campos inválidos na requisição.");
		List<Map<String, String>> errors = exception.getBindingResult().getFieldErrors().stream()
				.map(error -> Map.of("field", error.getField(), "message", String.valueOf(error.getDefaultMessage())))
				.toList();
		problem.setProperty("errors", errors);
		return handleExceptionInternal(exception, problem, headers, status, request);
	}

	@Override
	protected ResponseEntity<Object> handleHttpMessageNotReadable(HttpMessageNotReadableException exception,
			HttpHeaders headers, HttpStatusCode status, WebRequest request) {
		ProblemDetail problem = Problems.of(status, "malformed_request", "O corpo da requisição não pôde ser lido.");
		return handleExceptionInternal(exception, problem, headers, status, request);
	}

}
