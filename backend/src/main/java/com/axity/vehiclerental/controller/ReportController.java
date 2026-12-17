package com.axity.vehiclerental.controller;

import com.axity.vehiclerental.dto.PageResponse;
import com.axity.vehiclerental.dto.RentalResponse;
import com.axity.vehiclerental.dto.ReportSummaryResponse;
import com.axity.vehiclerental.dto.VehicleAvailabilityResponse;
import com.axity.vehiclerental.entity.RentalStatus;
import com.axity.vehiclerental.service.ReportService;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/reports")
public class ReportController {

    private final ReportService reportService;

    public ReportController(ReportService reportService) {
        this.reportService = reportService;
    }

    @GetMapping("/summary")
    public ReportSummaryResponse summary(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return reportService.summary(from, to);
    }

    @GetMapping("/rentals")
    public PageResponse<RentalResponse> rentalsByPeriod(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false) RentalStatus status,
            @PageableDefault(size = 20, sort = "startDate",
                    direction = Sort.Direction.DESC) Pageable pageable) {
        return reportService.rentalsByPeriod(from, to, status, pageable);
    }

    @GetMapping("/active-rentals")
    public PageResponse<RentalResponse> activeRentals(
            @PageableDefault(size = 20, sort = "plannedEndDate",
                    direction = Sort.Direction.ASC) Pageable pageable) {
        return reportService.activeRentals(pageable);
    }

    @GetMapping("/vehicle-availability")
    public VehicleAvailabilityResponse vehicleAvailability() {
        return reportService.vehicleAvailability();
    }
}
