package com.showstopper.api.core.exception;

import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class GlobalExceptionHandlerTest {

    private GlobalExceptionHandler handler;
    private HttpServletRequest request;

    @BeforeEach
    void setUp() {
        handler = new GlobalExceptionHandler();
        request = mock(HttpServletRequest.class);
        when(request.getRequestURI()).thenReturn("/api/test");
    }

    @Test
    void handleBusinessException_returns400() {
        ResponseEntity<ErrorResponse> res = handler.handleBusinessException(
                new BusinessException("regla"), request);

        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(res.getBody().getMessage()).isEqualTo("regla");
        assertThat(res.getBody().getPath()).isEqualTo("/api/test");
    }

    @Test
    void handleResourceNotFound_returns404() {
        ResponseEntity<ErrorResponse> res = handler.handleResourceNotFoundException(
                new ResourceNotFoundException("no existe"), request);

        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void handleBadCredentials_returns401() {
        ResponseEntity<ErrorResponse> res = handler.handleBadCredentialsException(
                new BadCredentialsException("bad"), request);

        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void handleDisabled_returns403() {
        ResponseEntity<ErrorResponse> res = handler.handleDisabledException(
                new DisabledException("off"), request);

        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void handleAccessDenied_returns403() {
        ResponseEntity<ErrorResponse> res = handler.handleAccessDeniedException(
                new AccessDeniedException("denied"), request);

        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void handleUsernameNotFound_returns404() {
        ResponseEntity<ErrorResponse> res = handler.handleUsernameNotFoundException(
                new UsernameNotFoundException("user"), request);

        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void handleMissingParams_returns400() throws Exception {
        ResponseEntity<ErrorResponse> res = handler.handleMissingParams(
                new MissingServletRequestParameterException("id", "Integer"), request);

        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(res.getBody().getMessage()).contains("id");
    }

    @Test
    void handleTypeMismatch_returns400() {
        MethodArgumentTypeMismatchException ex = new MethodArgumentTypeMismatchException(
                "x", Integer.class, "id", null, null);
        ResponseEntity<ErrorResponse> res = handler.handleTypeMismatch(ex, request);

        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void handleNotReadable_returns400() {
        ResponseEntity<ErrorResponse> res = handler.handleNotReadable(
                new HttpMessageNotReadableException("json"), request);

        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void handleGlobalException_returns500() {
        ResponseEntity<ErrorResponse> res = handler.handleGlobalException(
                new RuntimeException("boom"), request);

        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
    }
}
