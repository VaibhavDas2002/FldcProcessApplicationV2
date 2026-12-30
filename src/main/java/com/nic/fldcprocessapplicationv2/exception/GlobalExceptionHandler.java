package com.nic.fldcprocessapplicationv2.exception;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import com.nic.fldcprocessapplicationv2.dto.response.ApiResponse;

import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

        @ExceptionHandler(MethodArgumentNotValidException.class)
        public ResponseEntity<ApiResponse<Void>> handleValidationException(
                        MethodArgumentNotValidException ex, HttpServletRequest request) {

                Map<String, String> fieldErrors = new LinkedHashMap<>();
                for (FieldError error : ex.getBindingResult().getFieldErrors()) {
                        fieldErrors.putIfAbsent(error.getField(), error.getDefaultMessage());
                }

                log.warn("Validation failed on {} {}: {}", request.getMethod(), request.getRequestURI(), fieldErrors);

                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                                .body(ApiResponse.error(HttpStatus.BAD_REQUEST, "Validation failed", fieldErrors));
        }

        @ExceptionHandler(HttpMessageNotReadableException.class)
        public ResponseEntity<ApiResponse<Void>> handleMessageNotReadable(
                        HttpMessageNotReadableException ex, HttpServletRequest request) {

                log.warn("Unreadable HTTP request body on {} {}: {}",
                                request.getMethod(), request.getRequestURI(), ex.getMessage());

                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                                .body(ApiResponse.error(HttpStatus.BAD_REQUEST,
                                                "Request body is missing or malformed"));
        }

        @ExceptionHandler(MethodArgumentTypeMismatchException.class)
        public ResponseEntity<ApiResponse<Void>> handleTypeMismatch(
                        MethodArgumentTypeMismatchException ex, HttpServletRequest request) {

                String message = "Invalid value for parameter '" + ex.getName() + "'";

                log.warn("Type mismatch on {} {}: {}", request.getMethod(), request.getRequestURI(), message);

                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                                .body(ApiResponse.error(HttpStatus.BAD_REQUEST, message));
        }

        @ExceptionHandler(IllegalArgumentException.class)
        public ResponseEntity<ApiResponse<Void>> handleIllegalArgument(
                        IllegalArgumentException ex, HttpServletRequest request) {

                log.warn("Illegal argument on {} {}: {}",
                                request.getMethod(), request.getRequestURI(), ex.getMessage());

                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                                .body(ApiResponse.error(HttpStatus.BAD_REQUEST, ex.getMessage()));
        }

        @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
        public ResponseEntity<ApiResponse<Void>> handleMethodNotSupported(
                        HttpRequestMethodNotSupportedException ex, HttpServletRequest request) {

                log.warn("Method not allowed on {} {}: {}",
                                request.getMethod(), request.getRequestURI(), ex.getMessage());

                return ResponseEntity.status(HttpStatus.METHOD_NOT_ALLOWED)
                                .body(ApiResponse.error(HttpStatus.METHOD_NOT_ALLOWED, ex.getMessage()));
        }

        @ExceptionHandler(ResourceNotFoundException.class)
        public ResponseEntity<ApiResponse<Void>> handleResourceNotFound(
                        ResourceNotFoundException ex, HttpServletRequest request) {

                log.warn("Resource not found on {} {}: {}",
                                request.getMethod(), request.getRequestURI(), ex.getMessage());

                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                                .body(ApiResponse.error(HttpStatus.NOT_FOUND, ex.getMessage()));
        }

        @ExceptionHandler(InvalidWorkflowStateException.class)
        public ResponseEntity<ApiResponse<Void>> handleInvalidWorkflowState(
                        InvalidWorkflowStateException ex, HttpServletRequest request) {

                log.warn("Invalid workflow state on {} {}: {}",
                                request.getMethod(), request.getRequestURI(), ex.getMessage());

                return ResponseEntity.status(HttpStatus.CONFLICT)
                                .body(ApiResponse.error(HttpStatus.CONFLICT, ex.getMessage()));
        }

        @ExceptionHandler(WorkflowPersistenceException.class)
        public ResponseEntity<ApiResponse<Void>> handleWorkflowPersistence(
                        WorkflowPersistenceException ex, HttpServletRequest request) {

                log.error("Workflow persistence failed on {} {}", request.getMethod(), request.getRequestURI(), ex);

                return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                                .body(ApiResponse.error(HttpStatus.INTERNAL_SERVER_ERROR,
                                                "Failed to process workflow action. Please try again later."));
        }

        @ExceptionHandler(NoResourceFoundException.class)
        public ResponseEntity<ApiResponse<Void>> handleNoResourceFound(
                        NoResourceFoundException ex, HttpServletRequest request) {

                log.warn("No resource found on {} {}: {}",
                                request.getMethod(), request.getRequestURI(), ex.getMessage());

                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                                .body(ApiResponse.error(HttpStatus.NOT_FOUND, "Resource not found"));
        }

        @ExceptionHandler(DataAccessException.class)
        public ResponseEntity<ApiResponse<Void>> handleDataAccessException(
                        DataAccessException ex, HttpServletRequest request) {

                log.error("Database error occurred on {} {}", request.getMethod(), request.getRequestURI(), ex);

                return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                                .body(ApiResponse.error(HttpStatus.INTERNAL_SERVER_ERROR,
                                                "A database error occurred. Please try again later."));
        }

        @ExceptionHandler(Exception.class)
        public ResponseEntity<ApiResponse<Void>> handleGenericException(
                        Exception ex, HttpServletRequest request) {

                log.error("Unhandled exception occurred on {} {}", request.getMethod(), request.getRequestURI(), ex);

                return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                                .body(ApiResponse.error(HttpStatus.INTERNAL_SERVER_ERROR,
                                                "An unexpected error occurred. Please try again later."));
        }

}
