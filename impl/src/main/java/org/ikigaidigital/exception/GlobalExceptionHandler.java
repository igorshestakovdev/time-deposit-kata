package org.ikigaidigital.exception;

import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.ikigaidigital.api.dto.common.ApiErrorCode;
import org.ikigaidigital.api.dto.common.ApiErrorResponse;
import org.ikigaidigital.config.RequestIdFilter;
import org.slf4j.MDC;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpMediaTypeNotAcceptableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.io.IOException;

@RestControllerAdvice
@RequiredArgsConstructor
@Slf4j
public class GlobalExceptionHandler {

    private final ApiErrorWriter apiErrorWriter;

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    ResponseEntity<ApiErrorResponse> handleTypeMismatch(MethodArgumentTypeMismatchException exception) {

        String detail = "Invalid value for parameter '" + exception.getName() + "'";

        return error(HttpStatus.BAD_REQUEST, ApiErrorCode.INVALID_REQUEST, detail);
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    ResponseEntity<ApiErrorResponse> handleMissingParameter(MissingServletRequestParameterException exception) {

        String detail = "Missing required parameter '" + exception.getParameterName() + "'";

        return error(HttpStatus.BAD_REQUEST, ApiErrorCode.INVALID_REQUEST, detail);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    ResponseEntity<ApiErrorResponse> handleUnreadableMessage(HttpMessageNotReadableException exception) {

        return error(HttpStatus.BAD_REQUEST, ApiErrorCode.INVALID_REQUEST, "Malformed request body");
    }

    @ExceptionHandler(NoResourceFoundException.class)
    ResponseEntity<ApiErrorResponse> handleMissingResource(NoResourceFoundException exception) {

        return error(HttpStatus.NOT_FOUND, ApiErrorCode.NOT_FOUND, "Resource not found");
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    ResponseEntity<ApiErrorResponse> handleMethodNotSupported(HttpRequestMethodNotSupportedException exception) {

        return error(HttpStatus.METHOD_NOT_ALLOWED, ApiErrorCode.METHOD_NOT_ALLOWED, "Method not allowed");
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    ResponseEntity<ApiErrorResponse> handleUnsupportedMediaType(HttpMediaTypeNotSupportedException exception) {

        return error(HttpStatus.UNSUPPORTED_MEDIA_TYPE, ApiErrorCode.UNSUPPORTED_MEDIA_TYPE,
                "Unsupported media type");
    }

    @ExceptionHandler(HttpMediaTypeNotAcceptableException.class)
    void handleNotAcceptable(HttpMediaTypeNotAcceptableException exception, HttpServletResponse response)
            throws IOException {

        apiErrorWriter.write(response, HttpStatus.NOT_ACCEPTABLE, ApiErrorCode.NOT_ACCEPTABLE,
                "No acceptable representation");
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<ApiErrorResponse> handleUnexpected(Exception exception) {

        log.error("Unexpected error while handling request", exception);

        return error(HttpStatus.INTERNAL_SERVER_ERROR, ApiErrorCode.INTERNAL_ERROR, "Unexpected error occurred");
    }

    private ResponseEntity<ApiErrorResponse> error(HttpStatus status, ApiErrorCode code, String detail) {

        ApiErrorResponse body = ApiErrorResponse.of(code, detail, MDC.get(RequestIdFilter.REQUEST_ID_MDC_KEY));

        return ResponseEntity.status(status).body(body);
    }
}
