package com.kmgiefer.workbench.common;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.util.unit.DataSize;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * Turns exceptions into Problem Details with a stable {@code code}. The base class already
 * handles Spring's own exceptions; this adds the code and the application's exceptions.
 */
@RestControllerAdvice
class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

	private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

	private final DataSize maxFileSize;

	GlobalExceptionHandler(@Value("${spring.servlet.multipart.max-file-size}") DataSize maxFileSize) {
		this.maxFileSize = maxFileSize;
	}

	@ExceptionHandler
	ProblemDetail handleNotFound(NotFoundException ex) {
		return withCode(ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage()));
	}

	/** The base class handles only the size-limit subclass; other malformed uploads would become a 500. */
	@ExceptionHandler
	ProblemDetail handleInvalidMultipart(MultipartException ex) {
		return withCode(ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST,
				"Send the file as multipart/form-data in a part named 'file'."));
	}

	@ExceptionHandler
	ProblemDetail handleConflict(ConflictException ex) {
		return withCode(ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage()));
	}

	@ExceptionHandler
	ProblemDetail handleForbidden(ForbiddenException ex) {
		return withCode(ProblemDetail.forStatusAndDetail(HttpStatus.FORBIDDEN, ex.getMessage()));
	}

	@ExceptionHandler
	ProblemDetail handleInvalidRequest(InvalidRequestException ex) {
		return withCode(withProblems(ProblemDetail.forStatus(HttpStatus.BAD_REQUEST),
				List.of(new FieldProblem(ex.field(), ex.getMessage()))));
	}

	@ExceptionHandler
	ProblemDetail handleUnexpected(Exception ex) {
		log.error("Unhandled exception", ex);
		return withCode(ProblemDetail.forStatusAndDetail(HttpStatus.INTERNAL_SERVER_ERROR,
				"Something went wrong. Please try again."));
	}

	@Override
	protected ResponseEntity<Object> handleHandlerMethodValidationException(HandlerMethodValidationException ex,
			HttpHeaders headers, HttpStatusCode status, WebRequest request) {
		List<FieldProblem> problems = ex.getParameterValidationResults()
			.stream()
			.flatMap(result -> result.getResolvableErrors()
				.stream()
				.map(error -> new FieldProblem(result.getMethodParameter().getParameterName(),
						error.getDefaultMessage())))
			.toList();
		return handleExceptionInternal(ex, withProblems(ex.getBody(), problems), headers, status, request);
	}

	@Override
	protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException ex,
			HttpHeaders headers, HttpStatusCode status, WebRequest request) {
		List<FieldProblem> problems = ex.getFieldErrors()
			.stream()
			.map(error -> new FieldProblem(error.getField(), error.getDefaultMessage()))
			.toList();
		return handleExceptionInternal(ex, withProblems(ex.getBody(), problems), headers, status, request);
	}

	@Override
	protected ResponseEntity<Object> handleMaxUploadSizeExceededException(MaxUploadSizeExceededException ex,
			HttpHeaders headers, HttpStatusCode status, WebRequest request) {
		ProblemDetail body = ProblemDetail.forStatusAndDetail(status,
				"The file is too large. The limit is %d MB.".formatted(maxFileSize.toMegabytes()));
		return handleExceptionInternal(ex, body, headers, status, request);
	}

	@Override
	protected ResponseEntity<Object> createResponseEntity(Object body, HttpHeaders headers, HttpStatusCode status,
			WebRequest request) {
		if (body instanceof ProblemDetail problem) {
			withCode(problem);
		}
		return super.createResponseEntity(body, headers, status, request);
	}

	private static ProblemDetail withProblems(ProblemDetail body, List<FieldProblem> problems) {
		body.setDetail("Some fields are not valid.");
		body.setProperty("errors", problems);
		return body;
	}

	private static ProblemDetail withCode(ProblemDetail problem) {
		HttpStatus status = HttpStatus.valueOf(problem.getStatus());
		problem.setProperty("code", switch (status) {
			case BAD_REQUEST -> "INVALID_REQUEST";
			case CONTENT_TOO_LARGE -> "FILE_TOO_LARGE";
			default -> status.name();
		});
		return problem;
	}

	record FieldProblem(String field, String message) {

	}

}
