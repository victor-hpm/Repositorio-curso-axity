package com.axity.vehiclerental.service;

import com.axity.vehiclerental.dto.PageResponse;
import com.axity.vehiclerental.dto.RentalResponse;
import com.axity.vehiclerental.dto.ReportSummaryResponse;
import com.axity.vehiclerental.dto.VehicleAvailabilityResponse;
import com.axity.vehiclerental.dto.VehicleResponse;
import com.axity.vehiclerental.entity.RentalStatus;
import com.axity.vehiclerental.entity.Vehicle;
import com.axity.vehiclerental.entity.VehicleStatus;
import com.axity.vehiclerental.exception.BusinessRuleException;
import com.axity.vehiclerental.repository.RentalRepository;
import com.axity.vehiclerental.repository.VehicleRepository;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** El periodo se filtra por fecha de inicio; ingresos confirmados solo de rentas RETURNED. */
@Service
@Transactional(readOnly = true)
public class ReportService {

    private static final LocalDate DEFAULT_FROM = LocalDate.of(1900, 1, 1);
    private static final LocalDate DEFAULT_TO = LocalDate.of(2999, 12, 31);

    private final RentalRepository rentalRepository;
    private final VehicleRepository vehicleRepository;
    private final RentalService rentalService;

    public ReportService(RentalRepository rentalRepository,
                         VehicleRepository vehicleRepository,
                         RentalService rentalService) {
        this.rentalRepository = rentalRepository;
        this.vehicleRepository = vehicleRepository;
        this.rentalService = rentalService;
    }

    public ReportSummaryResponse summary(LocalDate from, LocalDate to) {
        LocalDate start = from != null ? from : DEFAULT_FROM;
        LocalDate end = to != null ? to : DEFAULT_TO;
        validatePeriod(start, end);

        return new ReportSummaryResponse(
                start,
                end,
                rentalRepository.countByStartDateBetween(start, end),
                rentalRepository.countByStatusAndStartDateBetween(
                        RentalStatus.ACTIVE, start, end),
                rentalRepository.countByStatusAndStartDateBetween(
                        RentalStatus.RETURNED, start, end),
                rentalRepository.countByStatusAndStartDateBetween(
                        RentalStatus.CANCELLED, start, end),
                rentalRepository.sumBilledDaysExcludingStatusAndStartDateBetween(
                        RentalStatus.CANCELLED, start, end),
                amountOrZero(rentalRepository
                        .sumTotalAmountByStatusAndStartDateBetween(
                                RentalStatus.RETURNED, start, end)),
                amountOrZero(rentalRepository
                        .sumTotalAmountByStatusAndStartDateBetween(
                                RentalStatus.ACTIVE, start, end)));
    }

    public PageResponse<RentalResponse> rentalsByPeriod(
            LocalDate from, LocalDate to, RentalStatus status,
            Pageable pageable) {
        LocalDate start = from != null ? from : DEFAULT_FROM;
        LocalDate end = to != null ? to : DEFAULT_TO;
        validatePeriod(start, end);
        return rentalService.listByPeriod(start, end, status, pageable);
    }

    public PageResponse<RentalResponse> activeRentals(Pageable pageable) {
        return rentalService.list(RentalStatus.ACTIVE, null, null, pageable);
    }

    public VehicleAvailabilityResponse vehicleAvailability() {
        long available = vehicleRepository
                .countByStatusAndActiveTrue(VehicleStatus.AVAILABLE);
        long rented = vehicleRepository
                .countByStatusAndActiveTrue(VehicleStatus.RENTED);
        long maintenance = vehicleRepository
                .countByStatusAndActiveTrue(VehicleStatus.MAINTENANCE);
        long outOfService = vehicleRepository
                .countByStatusAndActiveTrue(VehicleStatus.OUT_OF_SERVICE);

        List<VehicleResponse> availableVehicles = vehicleRepository
                .findByStatusAndActiveTrueOrderByBrandAscModelAsc(
                        VehicleStatus.AVAILABLE)
                .stream()
                .map(this::toVehicleResponse)
                .toList();

        return new VehicleAvailabilityResponse(
                available + rented + maintenance + outOfService,
                available, rented, maintenance, outOfService,
                availableVehicles);
    }

    private void validatePeriod(LocalDate from, LocalDate to) {
        if (to.isBefore(from)) {
            throw new BusinessRuleException(
                    "La fecha final del periodo no puede ser anterior a la inicial");
        }
    }

    private BigDecimal amountOrZero(BigDecimal amount) {
        return amount != null ? amount : BigDecimal.ZERO;
    }

    private VehicleResponse toVehicleResponse(Vehicle vehicle) {
        return new VehicleResponse(
                vehicle.getId(),
                vehicle.getCategory().getId(),
                vehicle.getCategory().getName(),
                vehicle.getBrand(),
                vehicle.getModel(),
                vehicle.getModelYear(),
                vehicle.getLicensePlate(),
                vehicle.getColor(),
                vehicle.getDailyRate(),
                vehicle.getStatus(),
                vehicle.getConditionNotes(),
                vehicle.isActive(),
                vehicle.getCreatedAt(),
                vehicle.getUpdatedAt());
    }
}
