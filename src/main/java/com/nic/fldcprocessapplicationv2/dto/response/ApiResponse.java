package com.nic.fldcprocessapplicationv2.dto.response;

import java.time.LocalDateTime;

import org.springframework.http.HttpStatus;

import com.fasterxml.jackson.annotation.JsonInclude;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ApiResponse<T> {

    private String status;
    private int http_code;
    private String message;
    private T data;
    private Object extraData;
    private Object errors;

    @Builder.Default
    private LocalDateTime timestamp = LocalDateTime.now();

    public static <T> ApiResponse<T> success(HttpStatus httpStatus, String message, T data) {
        return ApiResponse.<T>builder()
                .status("SUCCESS")
                .http_code(httpStatus.value())
                .message(message)
                .data(data)
                .timestamp(LocalDateTime.now())
                .build();
    }

    public static <T> ApiResponse<T> success(HttpStatus httpStatus, String message, Object extraData, T data) {
        return ApiResponse.<T>builder()
                .status("SUCCESS")
                .http_code(httpStatus.value())
                .message(message)
                .data(data)
                .extraData(extraData)
                .timestamp(LocalDateTime.now())
                .build();
    }

    public static <T> ApiResponse<T> success(String message, T data) {
        return success(HttpStatus.OK, message, data);
    }

    public static <T> ApiResponse<T> successWithExtraData(String message, Object extraData, T data) {
        return success(HttpStatus.OK, message, extraData, data);
    }

    public static <T> ApiResponse<T> success(String message) {
        return success(HttpStatus.OK, message, null);
    }

    public static <T> ApiResponse<T> error(HttpStatus httpStatus, String message, Object errors) {
        return ApiResponse.<T>builder()
                .status("ERROR")
                .http_code(httpStatus.value())
                .message(message)
                .errors(errors)
                .timestamp(LocalDateTime.now())
                .build();
    }

    public static <T> ApiResponse<T> error(HttpStatus httpStatus, String message) {
        return error(httpStatus, message, null);
    }

}
