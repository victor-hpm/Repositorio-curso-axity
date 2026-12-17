package com.axity.vehiclerental.service;

import com.axity.vehiclerental.dto.PageResponse;
import com.axity.vehiclerental.dto.RentalResponse;
import com.axity.vehiclerental.dto.ReportSummaryResponse;
import com.axity.vehiclerental.dto.VehicleAvailabilityResponse;
import com.axity.vehiclerental.entity.RentalStatus;
import com.axity.vehiclerental.entity.Vehicle;
import com.axity.vehiclerental.entity.VehicleCategory;
import com.axity.vehiclerental.entity.VehicleStatus;
import com.axity.vehiclerental.exception.BusinessRuleException;
import com.axity.vehiclerental.repository.RentalRepository;
import com.axity.vehiclerental.repository.VehicleRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ReportServiceTest {

    private RentalRepository rentalRepository;
    private VehicleRepository vehicleRepository;
    private RentalService rentalService;
    private ReportService reportService;

    @BeforeEach
    void setUp() {
        rentalRepository = mock(RentalRepository.class);
        vehicleRepository = mock(VehicleRepository.class);
        rentalService = mock(RentalService.class);
        reportService = new ReportService(
                rentalRepository, vehicleRepository, rentalService);
    }

    @Test
    void summaryAggregatesRentalsAndRevenue() {
        LocalDate from = LocalDate.of(2026, 12, 1);
        LocalDate to = LocalDate.of(2026, 12, 31);
        when(rentalRepository.countByStartDateBetween(from, to)).thenReturn(4L);
        when(rentalRepository.countByStatusAndStartDateBetween(
                RentalStatus.ACTIVE, from, to)).thenReturn(1L);
        when(rentalRepository.countByStatusAndStartDateBetween(
                RentalStatus.RETURNED, from, to)).thenReturn(3L);
        when(rentalRepository.countByStatusAndStartDateBetween(
                RentalStatus.CANCELLED, from, to)).thenReturn(0L);
        when(rentalRepository.sumBilledDaysExcludingStatusAndStartDateBetween(
                RentalStatus.CANCELLED, from, to)).thenReturn(13L);
        when(rentalRepository.sumTotalAmountByStatusAndStartDateBetween(
                RentalStatus.RETURNED, from, to))
                .thenReturn(new BigDecimal("8620.00"));
        when(rentalRepository.sumTotalAmountByStatusAndStartDateBetween(
                RentalStatus.ACTIVE, from, to))
                .thenReturn(new BigDecimal("1860.00"));

        ReportSummaryResponse response = reportService.summary(from, to);

        assertThat(response.totalRentals()).isEqualTo(4);
        assertThat(response.activeRentals()).isEqualTo(1);
        assertThat(response.returnedRentals()).isEqualTo(3);
        assertThat(response.billedDays()).isEqualTo(13);
        assertThat(response.returnedRevenue())
                .isEqualByComparingTo("8620.00");
        assertThat(response.activeProjectedAmount())
                .isEqualByComparingTo("1860.00");
    }

    @Test
    void summaryWithInvalidPeriodThrowsBusinessRule() {
        assertThatThrownBy(() -> reportService.summary(
                LocalDate.of(2026, 12, 31), LocalDate.of(2026, 12, 1)))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void vehicleAvailabilityCountsByStatus() {
        Vehicle available = new Vehicle(
                new VehicleCategory("Económico", null),
                "Nissan", "March", 2022, "ECO-101", "Blanco",
                new BigDecimal("550.00"), VehicleStatus.AVAILABLE, null);
        when(vehicleRepository.countByStatusAndActiveTrue(
                VehicleStatus.AVAILABLE)).thenReturn(4L);
        when(vehicleRepository.countByStatusAndActiveTrue(
                VehicleStatus.RENTED)).thenReturn(1L);
        when(vehicleRepository.countByStatusAndActiveTrue(
                VehicleStatus.MAINTENANCE)).thenReturn(1L);
        when(vehicleRepository.countByStatusAndActiveTrue(
                VehicleStatus.OUT_OF_SERVICE)).thenReturn(0L);
        when(vehicleRepository
                .findByStatusAndActiveTrueOrderByBrandAscModelAsc(
                        VehicleStatus.AVAILABLE))
                .thenReturn(List.of(available));

        VehicleAvailabilityResponse response =
                reportService.vehicleAvailability();

        assertThat(response.totalVehicles()).isEqualTo(6);
        assertThat(response.available()).isEqualTo(4);
        assertThat(response.rented()).isEqualTo(1);
        assertThat(response.maintenance()).isEqualTo(1);
        assertThat(response.availableVehicles()).hasSize(1);
        assertThat(response.availableVehicles().get(0).licensePlate())
                .isEqualTo("ECO-101");
    }

    @Test
    void activeRentalsDelegatesToRentalService() {
        Pageable pageable = PageRequest.of(0, 20);
        PageResponse<RentalResponse> expected =
                new PageResponse<>(List.of(), 0, 20, 0, 0);
        when(rentalService.list(RentalStatus.ACTIVE, null, null, pageable))
                .thenReturn(expected);

        PageResponse<RentalResponse> response =
                reportService.activeRentals(pageable);

        assertThat(response).isSameAs(expected);
        verify(rentalService).list(RentalStatus.ACTIVE, null, null, pageable);
    }
}
