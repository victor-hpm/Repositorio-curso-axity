package com.axity.vehiclerental.exception;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;

import static org.assertj.core.api.Assertions.assertThat;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void businessRuleViolationReturnsConflict() {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/rentals");

        ResponseEntity<ApiError> response = handler.handleBusinessRule(
                new BusinessRuleException("El vehículo no está disponible"), request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().message())
                .isEqualTo("El vehículo no está disponible");
        assertThat(response.getBody().path()).isEqualTo("/api/rentals");
    }

    @Test
    void missingResourceReturnsNotFound() {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/vehicles/99");

        ResponseEntity<ApiError> response = handler.handleNotFound(
                new ResourceNotFoundException("Vehículo", 99), request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().message())
                .isEqualTo("Vehículo no encontrado con id 99");
    }
}
