package com.axity.vehiclerental.security;

import com.axity.vehiclerental.config.AppProperties;
import com.axity.vehiclerental.entity.Employee;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;

/** Emite el JWT. Solo lleva datos no sensibles: nunca la contraseña ni su hash. */
@Service
public class JwtTokenService {

    private final JwtEncoder jwtEncoder;
    private final AppProperties properties;

    public JwtTokenService(JwtEncoder jwtEncoder, AppProperties properties) {
        this.jwtEncoder = jwtEncoder;
        this.properties = properties;
    }

    public String generateToken(Employee employee) {
        Instant now = Instant.now();
        Duration ttl = Duration.ofMillis(properties.jwt().expirationMs());

        JwtClaimsSet.Builder claimsBuilder = JwtClaimsSet.builder()
                .issuer(properties.jwt().issuer())
                .issuedAt(now)
                .expiresAt(now.plus(ttl))
                .subject(employee.getUsername())
                .claim("name", employee.getFullName())
                .claim("role", employee.getRole());
        if (employee.getId() != null) {
            claimsBuilder.claim("employeeId", employee.getId());
        }
        JwtClaimsSet claims = claimsBuilder.build();

        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        return jwtEncoder.encode(JwtEncoderParameters.from(header, claims))
                .getTokenValue();
    }

    public long expirationSeconds() {
        return Duration.ofMillis(properties.jwt().expirationMs()).toSeconds();
    }
}
