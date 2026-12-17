package com.axity.vehiclerental.service;

import com.axity.vehiclerental.dto.RentalCreateRequest;
import com.axity.vehiclerental.dto.RentalResponse;
import com.axity.vehiclerental.dto.RentalReturnRequest;
import com.axity.vehiclerental.entity.Customer;
import com.axity.vehiclerental.entity.Employee;
import com.axity.vehiclerental.entity.Rental;
import com.axity.vehiclerental.entity.RentalStatus;
import com.axity.vehiclerental.entity.Vehicle;
import com.axity.vehiclerental.entity.VehicleCategory;
import com.axity.vehiclerental.entity.VehicleStatus;
import com.axity.vehiclerental.exception.BusinessRuleException;
import com.axity.vehiclerental.repository.CustomerRepository;
import com.axity.vehiclerental.repository.EmployeeRepository;
import com.axity.vehiclerental.repository.RentalRepository;
import com.axity.vehiclerental.repository.VehicleRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class RentalServiceTest {

    private RentalRepository rentalRepository;
    private CustomerRepository customerRepository;
    private VehicleRepository vehicleRepository;
    private EmployeeRepository employeeRepository;
    private RentalService rentalService;

    private Customer customer;
    private Vehicle vehicle;
    private Employee employee;

    @BeforeEach
    void setUp() {
        rentalRepository = mock(RentalRepository.class);
        customerRepository = mock(CustomerRepository.class);
        vehicleRepository = mock(VehicleRepository.class);
        employeeRepository = mock(EmployeeRepository.class);
        rentalService = new RentalService(
                rentalRepository, customerRepository,
                vehicleRepository, employeeRepository);

        customer = new Customer("Ana Martínez", "Av. Reforma 100",
                LocalDate.of(1992, 3, 18), "555-100-2001");
        vehicle = new Vehicle(new VehicleCategory("Económico", null),
                "Nissan", "March", 2022, "ECO-101", "Blanco",
                new BigDecimal("550.00"), VehicleStatus.AVAILABLE,
                "Sin daños visibles");
        employee = new Employee("EMP-001", "Empleado de Prueba",
                LocalDate.of(1990, 5, 20), "555-000-0001",
                "empleado", "hash", "EMPLOYEE", true);

        when(customerRepository.findById(1L)).thenReturn(Optional.of(customer));
        when(vehicleRepository.findById(1L)).thenReturn(Optional.of(vehicle));
        when(employeeRepository.findById(1L)).thenReturn(Optional.of(employee));
        when(rentalRepository.save(any(Rental.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(vehicleRepository.save(any(Vehicle.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void createRentalCalculatesTotalAndMarksVehicleRented() {
        when(rentalRepository
                .existsByVehicleIdAndStatusAndStartDateLessThanEqualAndPlannedEndDateGreaterThanEqual(
                        eq(null), eq(RentalStatus.ACTIVE), any(), any()))
                .thenReturn(false);

        RentalResponse response = rentalService.create(1L, createRequest(
                LocalDate.of(2026, 12, 16), LocalDate.of(2026, 12, 19)));

        assertThat(response.status()).isEqualTo(RentalStatus.ACTIVE);
        assertThat(response.billedDays()).isEqualTo(3);
        assertThat(response.appliedDailyRate())
                .isEqualByComparingTo("550.00");
        assertThat(response.totalAmount()).isEqualByComparingTo("1650.00");
        assertThat(vehicle.getStatus()).isEqualTo(VehicleStatus.RENTED);
    }

    @Test
    void createRentalWithUnavailableVehicleThrowsBusinessRule() {
        vehicle.markRented("Rentado");

        assertThatThrownBy(() -> rentalService.create(1L, createRequest(
                LocalDate.of(2026, 12, 16), LocalDate.of(2026, 12, 19))))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void createRentalOverlappingActiveRentalThrowsBusinessRule() {
        when(rentalRepository
                .existsByVehicleIdAndStatusAndStartDateLessThanEqualAndPlannedEndDateGreaterThanEqual(
                        eq(null), eq(RentalStatus.ACTIVE), any(), any()))
                .thenReturn(true);

        assertThatThrownBy(() -> rentalService.create(1L, createRequest(
                LocalDate.of(2026, 12, 16), LocalDate.of(2026, 12, 19))))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void createRentalWithInvalidDatesThrowsBusinessRule() {
        assertThatThrownBy(() -> rentalService.create(1L, createRequest(
                LocalDate.of(2026, 12, 19), LocalDate.of(2026, 12, 19))))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void returnLateRecalculatesTotalAndFreesVehicle() {
        Rental rental = activeRental();
        when(rentalRepository.findById(10L)).thenReturn(Optional.of(rental));

        RentalResponse response = rentalService.registerReturn(10L,
                new RentalReturnRequest(LocalDate.of(2026, 12, 20),
                        "Sin daños visibles", "Un día tarde", false));

        assertThat(response.status()).isEqualTo(RentalStatus.RETURNED);
        assertThat(response.billedDays()).isEqualTo(4);
        assertThat(response.totalAmount()).isEqualByComparingTo("2200.00");
        assertThat(vehicle.getStatus()).isEqualTo(VehicleStatus.AVAILABLE);
    }

    @Test
    void returnWithIssuesSendsVehicleToMaintenance() {
        Rental rental = activeRental();
        when(rentalRepository.findById(10L)).thenReturn(Optional.of(rental));

        rentalService.registerReturn(10L,
                new RentalReturnRequest(LocalDate.of(2026, 12, 19),
                        "Falla en frenos", "Revisar antes de rentar", true));

        assertThat(vehicle.getStatus()).isEqualTo(VehicleStatus.MAINTENANCE);
        assertThat(vehicle.getConditionNotes()).isEqualTo("Falla en frenos");
    }

    @Test
    void returnAlreadyReturnedRentalThrowsBusinessRule() {
        Rental rental = activeRental();
        rental.registerReturn(LocalDate.of(2026, 12, 19),
                "Sin daños", null, 3, new BigDecimal("1650.00"));
        when(rentalRepository.findById(10L)).thenReturn(Optional.of(rental));

        assertThatThrownBy(() -> rentalService.registerReturn(10L,
                new RentalReturnRequest(LocalDate.of(2026, 12, 20),
                        "Sin daños", null, false)))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void cancelActiveRentalFreesVehicle() {
        Rental rental = activeRental();
        vehicle.markRented("Entregado en buen estado");
        when(rentalRepository.findById(10L)).thenReturn(Optional.of(rental));

        RentalResponse response = rentalService.cancel(10L);

        assertThat(response.status()).isEqualTo(RentalStatus.CANCELLED);
        assertThat(vehicle.getStatus()).isEqualTo(VehicleStatus.AVAILABLE);
    }

    private RentalCreateRequest createRequest(LocalDate start, LocalDate end) {
        return new RentalCreateRequest(
                1L, 1L, start, end, "Sin daños visibles");
    }

    private Rental activeRental() {
        return new Rental(customer, vehicle, employee,
                LocalDate.of(2026, 12, 16), LocalDate.of(2026, 12, 19),
                "Sin daños visibles", new BigDecimal("550.00"),
                3, new BigDecimal("1650.00"));
    }
}
