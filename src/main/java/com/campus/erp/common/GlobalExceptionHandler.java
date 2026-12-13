package com.campus.erp.common;

import com.campus.erp.logging.RequestMdc;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.annotation.Order;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.LinkedHashMap;
import java.util.stream.Collectors;

/**
 * Single exception boundary for the API. New code throws {@link ApiException}.
 */
@RestControllerAdvice
@Order(0)
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(ApiException.class)
    public ProblemDetail handleApi(ApiException exception) {
        ProblemDetail detail = ProblemDetail.forStatusAndDetail(exception.getStatus(), exception.getMessage());
        if (exception.getCode() != null) {
            detail.setProperty("code", exception.getCode());
        }
        detail.setProperty("message", exception.getMessage());
        attachRequestId(detail);
        return detail;
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail handleValidation(MethodArgumentNotValidException exception) {
        ProblemDetail detail = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Validation failed");
        detail.setProperty("message", "Validation failed");
        detail.setProperty("code", "VALIDATION_FAILED");
        detail.setProperty("fields", exception.getBindingResult().getFieldErrors().stream()
                .collect(Collectors.toMap(FieldError::getField, FieldError::getDefaultMessage, (left, right) -> left, LinkedHashMap::new)));
        attachRequestId(detail);
        return detail;
    }

    @ExceptionHandler(BadCredentialsException.class)
    public ProblemDetail handleBadCredentials(BadCredentialsException exception) {
        String message = exception.getMessage() != null ? exception.getMessage() : "Email or password is incorrect";
        ProblemDetail detail = ProblemDetail.forStatusAndDetail(HttpStatus.UNAUTHORIZED, message);
        detail.setProperty("message", message);
        attachRequestId(detail);
        return detail;
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ProblemDetail handleDenied(AccessDeniedException exception) {
        ProblemDetail detail = ProblemDetail.forStatusAndDetail(HttpStatus.FORBIDDEN, "You do not have permission");
        detail.setProperty("message", "You do not have permission");
        attachRequestId(detail);
        return detail;
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ProblemDetail handleConflict(DataIntegrityViolationException exception) {
        ProblemDetail detail = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, "The request conflicts with existing data");
        detail.setProperty("message", "The request conflicts with existing data");
        detail.setProperty("code", "CONFLICT");
        attachRequestId(detail);
        return detail;
    }

    @ExceptionHandler(Exception.class)
    public ProblemDetail handleUnexpected(Exception exception) {
        log.error("Unhandled API error", exception);
        ProblemDetail detail = ProblemDetail.forStatusAndDetail(HttpStatus.INTERNAL_SERVER_ERROR, "Something went wrong");
        detail.setProperty("message", "Something went wrong");
        attachRequestId(detail);
        return detail;
    }

    private static void attachRequestId(ProblemDetail detail) {
        String requestId = RequestMdc.getRequestId();
        if (requestId != null) {
            detail.setProperty("requestId", requestId);
        }
    }
}
