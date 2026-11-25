package com.orbone.server.common.error;

import com.orbone.server.common.audit.AbuseAuditMarker;
import com.orbone.server.common.audit.AbuseAuditType;
import com.orbone.server.common.ratelimit.RateLimitExceededException;
import com.orbone.server.problem.service.DuplicateProblemException;
import com.orbone.server.problem.service.DuplicateProblemInRequestException;
import com.orbone.server.problem.service.InvalidProblemReferenceRequestException;
import com.orbone.server.problem.service.ProblemNotFoundException;
import com.orbone.server.solution.service.SolutionInvalidDraftTransitionException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.BindingResult;
import org.springframework.web.HttpMediaTypeNotAcceptableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@Order(Ordered.LOWEST_PRECEDENCE)
@RestControllerAdvice
public class GlobalExceptionHandler {

  private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

  @ExceptionHandler(MethodArgumentNotValidException.class)
  public ResponseEntity<ErrorResponse> handleMethodArgumentNotValid(
      MethodArgumentNotValidException exception) {
    return errorResponse(ErrorCode.INVALID_FIELD, fieldErrors(exception.getBindingResult()));
  }

  @ExceptionHandler(ConstraintViolationException.class)
  public ResponseEntity<ErrorResponse> handleConstraintViolation(
      ConstraintViolationException exception) {
    List<FieldErrorResponse> fieldErrors =
        exception.getConstraintViolations().stream()
            .map(
                violation ->
                    new FieldErrorResponse(
                        violation.getPropertyPath().toString(),
                        validationReason(
                            violation
                                .getConstraintDescriptor()
                                .getAnnotation()
                                .annotationType()
                                .getSimpleName())))
            .toList();
    return errorResponse(ErrorCode.INVALID_FIELD, fieldErrors);
  }

  @ExceptionHandler(HandlerMethodValidationException.class)
  public ResponseEntity<ErrorResponse> handleHandlerMethodValidation() {
    return errorResponse(ErrorCode.INVALID_FIELD);
  }

  @ExceptionHandler(MissingServletRequestParameterException.class)
  public ResponseEntity<ErrorResponse> handleMissingRequestParameter(
      MissingServletRequestParameterException exception) {
    return errorResponse(
        ErrorCode.INVALID_FIELD,
        List.of(new FieldErrorResponse(exception.getParameterName(), "REQUIRED")));
  }

  @ExceptionHandler(HttpMessageNotReadableException.class)
  public ResponseEntity<ErrorResponse> handleHttpMessageNotReadable(
      HttpMessageNotReadableException exception) {
    if (exception.contains(InvalidProblemReferenceRequestException.class)) {
      return errorResponse(ErrorCode.INVALID_FIELD);
    }
    return errorResponse(ErrorCode.MALFORMED_REQUEST);
  }

  @ExceptionHandler(MethodArgumentTypeMismatchException.class)
  public ResponseEntity<ErrorResponse> handleMethodArgumentTypeMismatch(
      MethodArgumentTypeMismatchException exception) {
    return errorResponse(
        ErrorCode.INVALID_PATH_VARIABLE,
        List.of(new FieldErrorResponse(exception.getName(), "INVALID_FORMAT")));
  }

  @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
  public ResponseEntity<ErrorResponse> handleMethodNotSupported(
      HttpRequestMethodNotSupportedException exception) {
    HttpHeaders headers = new HttpHeaders();
    if (exception.getSupportedHttpMethods() != null) {
      headers.setAllow(exception.getSupportedHttpMethods());
    }
    return ResponseEntity.status(ErrorCode.METHOD_NOT_ALLOWED.status())
        .headers(headers)
        .body(ErrorResponse.from(ErrorCode.METHOD_NOT_ALLOWED));
  }

  @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
  public ResponseEntity<ErrorResponse> handleMediaTypeNotSupported() {
    return errorResponse(ErrorCode.UNSUPPORTED_MEDIA_TYPE);
  }

  @ExceptionHandler(HttpMediaTypeNotAcceptableException.class)
  public ResponseEntity<Void> handleMediaTypeNotAcceptable() {
    return ResponseEntity.status(HttpStatus.NOT_ACCEPTABLE).build();
  }

  @ExceptionHandler(DuplicateProblemInRequestException.class)
  public ResponseEntity<ErrorResponse> handleDuplicateProblemInRequest() {
    return errorResponse(ErrorCode.DUPLICATE_PROBLEM_IN_REQUEST);
  }

  @ExceptionHandler(InvalidProblemReferenceRequestException.class)
  public ResponseEntity<ErrorResponse> handleInvalidProblemReferenceRequest() {
    return errorResponse(ErrorCode.INVALID_FIELD);
  }

  @ExceptionHandler(ProblemNotFoundException.class)
  public ResponseEntity<ErrorResponse> handleProblemNotFound() {
    return errorResponse(ErrorCode.PROBLEM_NOT_FOUND);
  }

  @ExceptionHandler(DuplicateProblemException.class)
  public ResponseEntity<ErrorResponse> handleDuplicateProblem() {
    return errorResponse(ErrorCode.DUPLICATE_PROBLEM);
  }

  @ExceptionHandler(SolutionInvalidDraftTransitionException.class)
  public ResponseEntity<ErrorResponse> handleSolutionInvalidDraftTransition() {
    return errorResponse(ErrorCode.INVALID_FIELD);
  }

  @ExceptionHandler(RateLimitExceededException.class)
  public ResponseEntity<ErrorResponse> handleRateLimitExceeded(
      RateLimitExceededException exception, HttpServletRequest request) {
    AbuseAuditMarker.mark(request, AbuseAuditType.RATE_LIMIT_REJECTED);
    return ResponseEntity.status(ErrorCode.RATE_LIMITED.status())
        .header(HttpHeaders.RETRY_AFTER, Long.toString(exception.retryAfterSeconds()))
        .body(ErrorResponse.from(ErrorCode.RATE_LIMITED));
  }

  @ExceptionHandler(Exception.class)
  public ResponseEntity<ErrorResponse> handleUnexpectedException(Exception exception) {
    String requestId = RequestIdContext.getOrCreate();
    log.error("Unhandled exception. requestId={}", requestId, exception);
    return errorResponse(ErrorCode.INTERNAL_SERVER_ERROR);
  }

  private ResponseEntity<ErrorResponse> errorResponse(ErrorCode errorCode) {
    return errorResponse(errorCode, List.of());
  }

  private ResponseEntity<ErrorResponse> errorResponse(
      ErrorCode errorCode, List<FieldErrorResponse> fieldErrors) {
    return ResponseEntity.status(errorCode.status())
        .body(ErrorResponse.from(errorCode, fieldErrors));
  }

  private List<FieldErrorResponse> fieldErrors(BindingResult bindingResult) {
    Map<String, String> reasonsByField = new LinkedHashMap<>();
    bindingResult
        .getFieldErrors()
        .forEach(
            error ->
                reasonsByField.merge(
                    error.getField(),
                    validationReason(error.getCode()),
                    this::preferSpecificReason));
    return reasonsByField.entrySet().stream()
        .map(entry -> new FieldErrorResponse(entry.getKey(), entry.getValue()))
        .toList();
  }

  private String validationReason(String constraintName) {
    return switch (constraintName) {
      case "NotBlank", "NotNull", "NotEmpty" -> "REQUIRED";
      case "Email", "Pattern" -> "INVALID_FORMAT";
      case "Size", "Length" -> "INVALID_LENGTH";
      default -> "INVALID_VALUE";
    };
  }

  private String preferSpecificReason(String first, String second) {
    if ("REQUIRED".equals(first) || "REQUIRED".equals(second)) {
      return "REQUIRED";
    }
    return first;
  }
}
