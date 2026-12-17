package com.axity.vehiclerental.service;

import com.axity.vehiclerental.dto.PageResponse;
import com.axity.vehiclerental.dto.RentalCreateRequest;
import com.axity.vehiclerental.dto.RentalResponse;
import com.axity.vehiclerental.dto.RentalReturnRequest;
import com.axity.vehiclerental.entity.Customer;
import com.axity.vehiclerental.entity.Employee;
import com.axity.vehiclerental.entity.Rental;
import com.axity.vehiclerental.entity.RentalStatus;
import com.axity.vehiclerental.entity.Vehicle;
import com.axity.vehiclerental.entity.VehicleStatus;
import com.axity.vehiclerental.exception.BusinessRuleException;
import com.axity.vehiclerental.exception.ResourceNotFoundException;
import com.axity.vehiclerental.repository.CustomerRepository;
import com.axity.vehiclerental.repository.EmployeeRepository;
import com.axity.vehiclerental.repository.RentalRepository;
import com.axity.vehiclerental.repository.VehicleRepository;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

/** Rentas y devoluciones; cada operación es transaccional. */
@Service
@Transactional
public class RentalService {

    private final RentalRepository rentalRepository;
    private final CustomerRepository customerRepository;
    private final VehicleRepository vehicleRepository;
    private final EmployeeRepository employeeRepository;

    public RentalService(RentalRepository rentalRepository,
                         CustomerRepository customerRepository,
                         VehicleRepository vehicleRepository,
                         EmployeeRepository employeeRepository) {
        this.rentalRepository = rentalRepository;
        this.customerRepository = customerRepository;
        this.vehicleRepository = vehicleRepository;
        this.employeeRepository = employeeRepository;
    }

    @Transactional(readOnly = true)
    public PageResponse<RentalResponse> list(RentalStatus status, Long customerId,
                                             Long vehicleId, Pageable pageable) {
        Specification<Rental> specification = (root, query, criteriaBuilder) -> {
            if (query != null && Long.class != query.getResultType()) {
                root.fetch("customer", JoinType.LEFT);
                root.fetch("vehicle", JoinType.LEFT);
                root.fetch("employee", JoinType.LEFT);
            }
            List<Predicate> predicates = new ArrayList<>();
            if (status != null) {
                predicates.add(criteriaBuilder.equal(root.get("status"), status));
            }
            if (customerId != null) {
                predicates.add(criteriaBuilder.equal(
                        root.get("customer").get("id"), customerId));
            }
            if (vehicleId != null) {
                predicates.add(criteriaBuilder.equal(
                        root.get("vehicle").get("id"), vehicleId));
            }
            return criteriaBuilder.and(predicates.toArray(new Predicate[0]));
        };
        return PageResponse.from(
                rentalRepository.findAll(specification, pageable)
                        .map(this::toResponse));
    }

    @Transactional(readOnly = true)
    public PageResponse<RentalResponse> listByPeriod(
            LocalDate from, LocalDate to, RentalStatus status,
            Pageable pageable) {
        Specification<Rental> specification = (root, query, criteriaBuilder) -> {
            if (query != null && Long.class != query.getResultType()) {
                root.fetch("customer", JoinType.LEFT);
                root.fetch("vehicle", JoinType.LEFT);
                root.fetch("employee", JoinType.LEFT);
            }
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(criteriaBuilder.between(
                    root.get("startDate"), from, to));
            if (status != null) {
                predicates.add(criteriaBuilder.equal(root.get("status"), status));
            }
            return criteriaBuilder.and(predicates.toArray(new Predicate[0]));
        };
        return PageResponse.from(
                rentalRepository.findAll(specification, pageable)
                        .map(this::toResponse));
    }

    @Transactional(readOnly = true)
    public RentalResponse getById(Long id) {
        return toResponse(findById(id));
    }

    public RentalResponse create(Long employeeId, RentalCreateRequest request) {
        if (!request.plannedEndDate().isAfter(request.startDate())) {
            throw new BusinessRuleException(
                    "La fecha planeada de devolución debe ser posterior a la fecha de inicio");
        }

        Customer customer = customerRepository.findById(request.customerId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Cliente", request.customerId()));
        if (!customer.isActive()) {
            throw new BusinessRuleException("El cliente está desactivado");
        }

        Vehicle vehicle = vehicleRepository.findById(request.vehicleId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Vehículo", request.vehicleId()));
        if (!vehicle.isActive()) {
            throw new BusinessRuleException("El vehículo está desactivado");
        }
        if (vehicle.getStatus() != VehicleStatus.AVAILABLE) {
            throw new BusinessRuleException(
                    "El vehículo no está disponible para renta (estado actual: "
                            + vehicle.getStatus() + ")");
        }

        Employee employee = employeeRepository.findById(employeeId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Empleado", employeeId));
        if (!employee.isActive()) {
            throw new BusinessRuleException("El empleado está desactivado");
        }

        boolean overlaps = rentalRepository
                .existsByVehicleIdAndStatusAndStartDateLessThanEqualAndPlannedEndDateGreaterThanEqual(
                        vehicle.getId(), RentalStatus.ACTIVE,
                        request.plannedEndDate(), request.startDate());
        if (overlaps) {
            throw new BusinessRuleException(
                    "El vehículo ya tiene una renta activa en ese periodo");
        }

        int billedDays = billedDays(request.startDate(), request.plannedEndDate());
        BigDecimal appliedRate = vehicle.getDailyRate();
        BigDecimal total = appliedRate.multiply(BigDecimal.valueOf(billedDays));

        Rental rental = new Rental(
                customer, vehicle, employee,
                request.startDate(), request.plannedEndDate(),
                request.initialCondition().trim(),
                appliedRate, billedDays, total);

        Rental saved = rentalRepository.save(rental);
        vehicle.markRented(request.initialCondition().trim());
        vehicleRepository.save(vehicle);
        return toResponse(saved);
    }

    public RentalResponse registerReturn(Long id, RentalReturnRequest request) {
        Rental rental = findById(id);
        if (rental.getStatus() != RentalStatus.ACTIVE) {
            throw new BusinessRuleException(
                    "Solo una renta activa puede devolverse (estado actual: "
                            + rental.getStatus() + ")");
        }
        if (request.actualReturnDate().isBefore(rental.getStartDate())) {
            throw new BusinessRuleException(
                    "La fecha de devolución no puede ser anterior al inicio de la renta");
        }

        // Recálculo sin multa, con la tarifa guardada en la renta.
        int billedDays = billedDays(rental.getStartDate(), request.actualReturnDate());
        BigDecimal total = rental.getAppliedDailyRate()
                .multiply(BigDecimal.valueOf(billedDays));

        rental.registerReturn(
                request.actualReturnDate(),
                request.finalCondition().trim(),
                trimOrNull(request.returnObservations()),
                billedDays, total);
        Rental saved = rentalRepository.save(rental);

        Vehicle vehicle = rental.getVehicle();
        vehicle.markReturned(request.hasIssues(), request.finalCondition().trim());
        vehicleRepository.save(vehicle);
        return toResponse(saved);
    }

    public RentalResponse cancel(Long id) {
        Rental rental = findById(id);
        if (rental.getStatus() != RentalStatus.ACTIVE) {
            throw new BusinessRuleException(
                    "Solo una renta activa puede cancelarse (estado actual: "
                            + rental.getStatus() + ")");
        }
        rental.cancel();
        Rental saved = rentalRepository.save(rental);

        Vehicle vehicle = rental.getVehicle();
        vehicle.markAvailable();
        vehicleRepository.save(vehicle);
        return toResponse(saved);
    }

    // Días calendario con mínimo de uno: del 16 al 19 son 3.
    private int billedDays(LocalDate start, LocalDate end) {
        long days = ChronoUnit.DAYS.between(start, end);
        return (int) Math.max(1, days);
    }

    private Rental findById(Long id) {
        return rentalRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Renta", id));
    }

    private RentalResponse toResponse(Rental rental) {
        Vehicle vehicle = rental.getVehicle();
        return new RentalResponse(
                rental.getId(),
                rental.getCustomer().getId(),
                rental.getCustomer().getFullName(),
                vehicle.getId(),
                vehicle.getBrand() + " " + vehicle.getModel() + " "
                        + vehicle.getModelYear(),
                vehicle.getLicensePlate(),
                rental.getEmployee().getId(),
                rental.getEmployee().getFullName(),
                rental.getStartDate(),
                rental.getPlannedEndDate(),
                rental.getActualReturnDate(),
                rental.getStatus(),
                rental.getInitialCondition(),
                rental.getFinalCondition(),
                rental.getReturnObservations(),
                rental.getAppliedDailyRate(),
                rental.getBilledDays(),
                rental.getTotalAmount(),
                rental.getCreatedAt(),
                rental.getUpdatedAt());
    }

    private String trimOrNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
