package com.axity.vehiclerental.controller;

import com.axity.vehiclerental.dto.CurrentEmployeeResponse;
import com.axity.vehiclerental.dto.LoginRequest;
import com.axity.vehiclerental.dto.LoginResponse;
import com.axity.vehiclerental.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

    @GetMapping("/me")
    public CurrentEmployeeResponse me(@AuthenticationPrincipal Jwt jwt) {
        Number employeeId = jwt.getClaim("employeeId");
        return new CurrentEmployeeResponse(
                jwt.getSubject(),
                employeeId != null ? employeeId.longValue() : null,
                jwt.getClaimAsString("name"),
                jwt.getClaimAsString("role"));
    }
}
