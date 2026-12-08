package org.ikigaidigital.exception;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.ikigaidigital.api.dto.common.ApiErrorCode;
import org.ikigaidigital.api.dto.common.ApiErrorResponse;
import org.ikigaidigital.config.RequestIdFilter;
import org.slf4j.MDC;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

@Component
@RequiredArgsConstructor
public class ApiErrorWriter {

    private final ObjectMapper objectMapper;

    public void write(HttpServletResponse response, HttpStatus status, ApiErrorCode code, String detail)
            throws IOException {

        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());

        ApiErrorResponse error = ApiErrorResponse.of(code, detail, MDC.get(RequestIdFilter.REQUEST_ID_MDC_KEY));

        objectMapper.writeValue(response.getOutputStream(), error);
    }
}
