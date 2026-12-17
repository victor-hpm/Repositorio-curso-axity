package com.axity.vehiclerental.controller;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class HealthControllerTest {

    @Test
    void healthReportsServiceAsUp() {
        Map<String, Object> response = new HealthController().health();

        assertThat(response)
                .containsEntry("status", "UP")
                .containsEntry("service", "vehicle-rental-backend")
                .containsKey("timestamp");
    }
}
