package com.axity.vehiclerental.controller;

import com.axity.vehiclerental.dto.PageResponse;
import com.axity.vehiclerental.dto.RentalCreateRequest;
import com.axity.vehiclerental.dto.RentalResponse;
import com.axity.vehiclerental.dto.RentalReturnRequest;
import com.axity.vehiclerental.entity.RentalStatus;
import com.axity.vehiclerental.service.RentalService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;

@RestController
@RequestMapping("/api/rentals")
public class RentalController {

    private final RentalService rentalService;

    public RentalController(RentalService rentalService) {
        this.rentalService = rentalService;
    }

    @GetMapping
    public PageResponse<RentalResponse> list(
            @RequestParam(required = false) RentalStatus status,
            @RequestParam(required = false) Long customerId,
            @RequestParam(required = false) Long vehicleId,
            @PageableDefault(size = 20, sort = "startDate",
                    direction = Sort.Direction.DESC) Pageable pageable) {
        return rentalService.list(status, customerId, vehicleId, pageable);
    }

    @GetMapping("/{id}")
    public RentalResponse getById(@PathVariable Long id) {
        return rentalService.getById(id);
    }

    // El empleado sale del JWT, no del cuerpo de la petición.
    @PostMapping
    public ResponseEntity<RentalResponse> create(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody RentalCreateRequest request) {
        Number employeeId = jwt.getClaim("employeeId");
        if (employeeId == null) {
            throw new IllegalArgumentException(
                    "El token no contiene el identificador del empleado");
        }
        RentalResponse created = rentalService.create(
                employeeId.longValue(), request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    @PostMapping("/{id}/return")
    public RentalResponse registerReturn(
            @PathVariable Long id,
            @Valid @RequestBody RentalReturnRequest request) {
        return rentalService.registerReturn(id, request);
    }

    @PostMapping("/{id}/cancel")
    public RentalResponse cancel(@PathVariable Long id) {
        return rentalService.cancel(id);
    }
}
