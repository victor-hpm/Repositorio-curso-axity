package com.axity.vehiclerental.security;

import com.axity.vehiclerental.config.AppProperties;
import com.axity.vehiclerental.entity.Employee;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class JwtTokenServiceTest {

    @Test
    void generatedTokenCanBeDecodedWithSameSecret() {
        AppProperties properties = new AppProperties(
                new AppProperties.Cors(List.of("http://localhost:4200")),
                new AppProperties.Jwt(
                        "secreto-de-prueba-secreto-de-prueba-123456",
                        "https://vehicle-rental.local",
                        3_600_000L));

        JwtConfig jwtConfig = new JwtConfig(properties);
        JwtEncoder encoder = jwtConfig.jwtEncoder(jwtConfig.jwtSecretKey());
        JwtDecoder decoder = jwtConfig.jwtDecoder(jwtConfig.jwtSecretKey());
        JwtTokenService tokenService = new JwtTokenService(encoder, properties);

        Employee employee = new Employee(
                "EMP-001", "Empleado Demo", LocalDate.of(1990, 5, 20),
                "5512345678", "empleado", "hash", "EMPLOYEE", true);

        String token = tokenService.generateToken(employee);
        Jwt decoded = decoder.decode(token);

        assertThat(decoded.getSubject()).isEqualTo("empleado");
        assertThat(decoded.getClaimAsString("role")).isEqualTo("EMPLOYEE");
        assertThat(decoded.getClaimAsString("name")).isEqualTo("Empleado Demo");
        assertThat(decoded.getIssuer().toString()).isEqualTo("https://vehicle-rental.local");
        assertThat(decoded.getExpiresAt()).isAfter(decoded.getIssuedAt());
    }
}
