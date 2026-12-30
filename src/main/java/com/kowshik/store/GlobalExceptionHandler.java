package com.kowshik.store;

import java.util.Map;
import java.util.TreeMap;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.Errors;
import org.springframework.validation.method.ParameterErrors;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@RestControllerAdvice
public class GlobalExceptionHandler {

    public record ApiError(int status, String message, String path, Map<String, String> errors) {
    }

    @ExceptionHandler(ProductNotFoundException.class)
    ResponseEntity<ApiError> notFound(ProductNotFoundException ex, HttpServletRequest request) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(new ApiError(404, ex.getMessage(), request.getRequestURI(), Map.of()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<ApiError> invalidBody(MethodArgumentNotValidException ex, HttpServletRequest request) {
        Map<String, String> errors = new TreeMap<>();
        addFieldErrors(ex.getBindingResult(), errors);
        return badRequest(request, "Product validation failed", errors);
    }

    @ExceptionHandler(HandlerMethodValidationException.class)
    ResponseEntity<ApiError> invalidArguments(HandlerMethodValidationException ex, HttpServletRequest request) {
        Map<String, String> errors = new TreeMap<>();
        for (var result : ex.getParameterValidationResults()) {
            if (result instanceof ParameterErrors fields) {
                addFieldErrors(fields, errors);
            } else {
                String name = result.getMethodParameter().getParameterName();
                result.getResolvableErrors().forEach(error -> errors.putIfAbsent(name, error.getDefaultMessage()));
            }
        }
        return badRequest(request, "Request validation failed", errors);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    ResponseEntity<ApiError> invalidNumber(MethodArgumentTypeMismatchException ex, HttpServletRequest request) {
        return badRequest(request, "Invalid parameter", Map.of(ex.getName(), "must be a whole number"));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    ResponseEntity<ApiError> unreadableBody(HttpServletRequest request) {
        return badRequest(request, "Expected a JSON product with correctly typed fields", Map.of());
    }

    private void addFieldErrors(Errors source, Map<String, String> errors) {
        source.getFieldErrors().forEach(error -> errors.putIfAbsent(error.getField(), error.getDefaultMessage()));
    }

    private ResponseEntity<ApiError> badRequest(HttpServletRequest request, String message, Map<String, String> errors) {
        return ResponseEntity.badRequest().body(new ApiError(400, message, request.getRequestURI(), errors));
    }
}
