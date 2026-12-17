package com.axity.vehiclerental.service;

import com.axity.vehiclerental.dto.LoginRequest;
import com.axity.vehiclerental.dto.LoginResponse;
import com.axity.vehiclerental.entity.Employee;
import com.axity.vehiclerental.exception.InvalidCredentialsException;
import com.axity.vehiclerental.repository.EmployeeRepository;
import com.axity.vehiclerental.security.JwtTokenService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDate;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AuthServiceTest {

    private EmployeeRepository employeeRepository;
    private JwtTokenService jwtTokenService;
    private AuthService authService;
    private Employee employee;

    @BeforeEach
    void setUp() {
        employeeRepository = mock(EmployeeRepository.class);
        jwtTokenService = mock(JwtTokenService.class);
        PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
        authService = new AuthService(
                employeeRepository, passwordEncoder, jwtTokenService);

        employee = new Employee(
                "EMP-001", "Empleado Demo", LocalDate.of(1990, 5, 20),
                "5512345678", "empleado",
                passwordEncoder.encode("Empleado123!"),
                "EMPLOYEE", true);
    }

    @Test
    void loginWithValidCredentialsReturnsToken() {
        when(employeeRepository.findByUsername("empleado"))
                .thenReturn(Optional.of(employee));
        when(jwtTokenService.generateToken(employee)).thenReturn("token-de-prueba");
        when(jwtTokenService.expirationSeconds()).thenReturn(3600L);

        LoginResponse response = authService.login(
                new LoginRequest("empleado", "Empleado123!"));

        assertThat(response.accessToken()).isEqualTo("token-de-prueba");
        assertThat(response.tokenType()).isEqualTo("Bearer");
        assertThat(response.expiresInSeconds()).isEqualTo(3600L);
        assertThat(response.employee().username()).isEqualTo("empleado");
        assertThat(response.employee().role()).isEqualTo("EMPLOYEE");
    }

    @Test
    void loginWithWrongPasswordThrowsInvalidCredentials() {
        when(employeeRepository.findByUsername("empleado"))
                .thenReturn(Optional.of(employee));

        assertThatThrownBy(() -> authService.login(
                new LoginRequest("empleado", "clave-incorrecta")))
                .isInstanceOf(InvalidCredentialsException.class);
    }

    @Test
    void loginWithUnknownUserThrowsInvalidCredentials() {
        when(employeeRepository.findByUsername("nadie"))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.login(
                new LoginRequest("nadie", "Empleado123!")))
                .isInstanceOf(InvalidCredentialsException.class);
    }
}
