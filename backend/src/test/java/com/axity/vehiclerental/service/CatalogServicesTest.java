package com.axity.vehiclerental.service;

import com.axity.vehiclerental.dto.CustomerRequest;
import com.axity.vehiclerental.dto.CustomerResponse;
import com.axity.vehiclerental.dto.VehicleCategoryRequest;
import com.axity.vehiclerental.dto.VehicleRequest;
import com.axity.vehiclerental.dto.VehicleResponse;
import com.axity.vehiclerental.entity.Customer;
import com.axity.vehiclerental.entity.Vehicle;
import com.axity.vehiclerental.entity.VehicleCategory;
import com.axity.vehiclerental.entity.VehicleStatus;
import com.axity.vehiclerental.exception.BusinessRuleException;
import com.axity.vehiclerental.exception.ResourceNotFoundException;
import com.axity.vehiclerental.repository.CustomerRepository;
import com.axity.vehiclerental.repository.VehicleCategoryRepository;
import com.axity.vehiclerental.repository.VehicleRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class CatalogServicesTest {

    private CustomerRepository customerRepository;
    private VehicleCategoryRepository categoryRepository;
    private VehicleRepository vehicleRepository;
    private CustomerService customerService;
    private VehicleCategoryService categoryService;
    private VehicleService vehicleService;

    @BeforeEach
    void setUp() {
        customerRepository = mock(CustomerRepository.class);
        categoryRepository = mock(VehicleCategoryRepository.class);
        vehicleRepository = mock(VehicleRepository.class);
        customerService = new CustomerService(customerRepository);
        categoryService = new VehicleCategoryService(categoryRepository, vehicleRepository);
        vehicleService = new VehicleService(vehicleRepository, categoryRepository);
    }

    @Test
    void createCustomerSavesAndReturnsResponse() {
        when(customerRepository.save(any(Customer.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        CustomerResponse response = customerService.create(new CustomerRequest(
                " Ana López ", "Calle 1", LocalDate.of(1995, 3, 10), "5512345678"));

        assertThat(response.fullName()).isEqualTo("Ana López");
        assertThat(response.active()).isTrue();
    }

    @Test
    void getMissingCustomerThrowsNotFound() {
        when(customerRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> customerService.getById(99L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void createDuplicateCategoryThrowsBusinessRule() {
        when(categoryRepository.existsByNameIgnoreCase("Sedán")).thenReturn(true);

        assertThatThrownBy(() -> categoryService.create(
                new VehicleCategoryRequest("Sedán", "Autos")))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void deleteCategoryWithActiveVehiclesThrowsBusinessRule() {
        VehicleCategory category = new VehicleCategory("Sedán", "Autos");
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(category));
        when(vehicleRepository.existsByCategoryIdAndActiveTrue(1L)).thenReturn(true);

        assertThatThrownBy(() -> categoryService.delete(1L))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void createVehicleNormalizesPlateAndDefaultsAvailable() {
        VehicleCategory category = new VehicleCategory("Sedán", "Autos");
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(category));
        when(vehicleRepository.existsByLicensePlateIgnoreCase("ABC-123"))
                .thenReturn(false);
        when(vehicleRepository.save(any(Vehicle.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        VehicleResponse response = vehicleService.create(vehicleRequest("abc-123", null));

        assertThat(response.licensePlate()).isEqualTo("ABC-123");
        assertThat(response.status()).isEqualTo(VehicleStatus.AVAILABLE);
        assertThat(response.categoryName()).isEqualTo("Sedán");
    }

    @Test
    void createVehicleWithDuplicatePlateThrowsBusinessRule() {
        VehicleCategory category = new VehicleCategory("Sedán", "Autos");
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(category));
        when(vehicleRepository.existsByLicensePlateIgnoreCase("ABC-123"))
                .thenReturn(true);

        assertThatThrownBy(() -> vehicleService.create(vehicleRequest("ABC-123", null)))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void createVehicleWithManualRentedStatusThrowsBusinessRule() {
        VehicleCategory category = new VehicleCategory("Sedán", "Autos");
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(category));
        when(vehicleRepository.existsByLicensePlateIgnoreCase("ABC-123"))
                .thenReturn(false);

        assertThatThrownBy(() -> vehicleService.create(
                vehicleRequest("ABC-123", VehicleStatus.RENTED)))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void deleteRentedVehicleThrowsBusinessRule() {
        VehicleCategory category = new VehicleCategory("Sedán", "Autos");
        Vehicle vehicle = new Vehicle(category, "Nissan", "Versa", 2024,
                "ABC-123", "Blanco", new BigDecimal("650.00"),
                VehicleStatus.RENTED, null);
        when(vehicleRepository.findById(5L)).thenReturn(Optional.of(vehicle));

        assertThatThrownBy(() -> vehicleService.delete(5L))
                .isInstanceOf(BusinessRuleException.class);
    }

    private VehicleRequest vehicleRequest(String plate, VehicleStatus status) {
        return new VehicleRequest(
                1L, "Nissan", "Versa", 2024, plate, "Blanco",
                new BigDecimal("650.00"), status, "Sin detalles");
    }
}
