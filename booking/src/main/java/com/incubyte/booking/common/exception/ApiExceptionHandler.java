package com.incubyte.booking.common.exception;

import java.net.URI;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.NoHandlerFoundException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

@RestControllerAdvice
public class ApiExceptionHandler {
  private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

  @ExceptionHandler(ResponseStatusException.class)
  ProblemDetail handleStatusException(ResponseStatusException exception) {
    HttpStatus status = HttpStatus.valueOf(exception.getStatusCode().value());
    String message =
        exception.getReason() == null ? status.getReasonPhrase() : exception.getReason();
    if (status.is5xxServerError()) {
      log.error("Request failed with status {}: {}", status.value(), message, exception);
    } else {
      log.warn("Request rejected with status {}: {}", status.value(), message);
    }
    return problem(status, message);
  }

  @ExceptionHandler(MethodArgumentNotValidException.class)
  ProblemDetail handleValidationException(MethodArgumentNotValidException exception) {
    String message =
        exception.getBindingResult().getFieldErrors().stream()
            .map(error -> error.getField() + ": " + error.getDefaultMessage())
            .findFirst()
            .orElse("Request validation failed");
    log.warn("Request validation failed: {}", message);
    return problem(HttpStatus.BAD_REQUEST, message);
  }

  @ExceptionHandler({NoResourceFoundException.class, NoHandlerFoundException.class})
  ProblemDetail handleNotFound(Exception exception) {
    log.warn("Route or resource not found");
    return problem(HttpStatus.NOT_FOUND, "The requested resource was not found");
  }

  @ExceptionHandler(AccessDeniedException.class)
  ProblemDetail handleAccessDenied(AccessDeniedException exception) {
    log.warn("Request rejected: insufficient permissions");
    return problem(HttpStatus.FORBIDDEN, "Your account does not have permission to do that");
  }

  @ExceptionHandler(Exception.class)
  ProblemDetail handleUnexpectedException(Exception exception) {
    log.error("Unexpected request failure", exception);
    return problem(HttpStatus.INTERNAL_SERVER_ERROR, "An unexpected error occurred");
  }

  private ProblemDetail problem(HttpStatus status, String message) {
    ProblemDetail detail = ProblemDetail.forStatusAndDetail(status, message);
    detail.setType(URI.create("about:blank"));
    return detail;
  }
}
