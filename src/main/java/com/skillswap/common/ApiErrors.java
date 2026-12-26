package com.skillswap.common;

import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.*;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.beans.TypeMismatchException;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;

import java.time.Instant;
import java.util.List;

@RestControllerAdvice
public class ApiErrors {
    private static final Logger log = LoggerFactory.getLogger(ApiErrors.class);
    public record Failure(int status, String message, Instant timestamp, List<String> invalidFields) {}

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Failure> handle(Exception ex, HttpServletRequest request) {
        int code = ex instanceof ErrorResponse error ? error.getStatusCode().value() : 500;
        if (ex instanceof TypeMismatchException || ex instanceof HttpMessageNotReadableException
                || ex instanceof MissingServletRequestPartException) code = 400;
        if (ex instanceof MaxUploadSizeExceededException) code=413;
        if (ex instanceof AccessDeniedException) code=403;
        List<String> fields = ex instanceof MethodArgumentNotValidException validation
                ? validation.getBindingResult().getFieldErrors().stream().map(e -> e.getField()).distinct().toList()
                : List.of();
        String message = switch(code) {
            case 400 -> "Please check the submitted fields";
            case 401 -> "Sign in with valid credentials";
            case 403 -> "You cannot perform this action";
            case 404 -> "Item not found";
            case 409 -> "This action conflicts with the current state";
            case 413 -> "Choose a photo smaller than 2 MB";
            case 415 -> "Unsupported file format";
            default -> code >= 500 ? "Unexpected server error" : "Request could not be processed";
        };
        if (ex instanceof ResponseStatusException status && status.getReason()!=null && code < 500) {
            message = status.getReason();
        }
        if (code >= 500) log.error("Request failed: {} {} ({})",request.getMethod(),
                request.getRequestURI(),ex.getClass().getSimpleName());
        return ResponseEntity.status(code).body(new Failure(code,message,Instant.now(),fields));
    }
}
