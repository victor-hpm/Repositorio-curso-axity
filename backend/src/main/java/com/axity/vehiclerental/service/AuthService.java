package com.axity.vehiclerental.service;

import com.axity.vehiclerental.dto.LoginRequest;
import com.axity.vehiclerental.dto.LoginResponse;
import com.axity.vehiclerental.entity.Employee;
import com.axity.vehiclerental.exception.InvalidCredentialsException;
import com.axity.vehiclerental.repository.EmployeeRepository;
import com.axity.vehiclerental.security.JwtTokenService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final EmployeeRepository employeeRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenService jwtTokenService;

    public AuthService(EmployeeRepository employeeRepository,
                       PasswordEncoder passwordEncoder,
                       JwtTokenService jwtTokenService) {
        this.employeeRepository = employeeRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenService = jwtTokenService;
    }

    @Transactional(readOnly = true)
    public LoginResponse login(LoginRequest request) {
        Employee employee = employeeRepository.findByUsername(request.username())
                .filter(Employee::isActive)
                .filter(found -> passwordEncoder.matches(
                        request.password(), found.getPasswordHash()))
                .orElseThrow(InvalidCredentialsException::new);

        String token = jwtTokenService.generateToken(employee);

        return new LoginResponse(
                token,
                "Bearer",
                jwtTokenService.expirationSeconds(),
                new LoginResponse.EmployeeSummary(
                        employee.getId(),
                        employee.getUsername(),
                        employee.getFullName(),
                        employee.getRole()));
    }
}
