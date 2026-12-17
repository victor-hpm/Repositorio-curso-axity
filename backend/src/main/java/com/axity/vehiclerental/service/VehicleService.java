package com.axity.vehiclerental.service;

import com.axity.vehiclerental.dto.PageResponse;
import com.axity.vehiclerental.dto.VehicleRequest;
import com.axity.vehiclerental.dto.VehicleResponse;
import com.axity.vehiclerental.entity.Vehicle;
import com.axity.vehiclerental.entity.VehicleCategory;
import com.axity.vehiclerental.entity.VehicleStatus;
import com.axity.vehiclerental.exception.BusinessRuleException;
import com.axity.vehiclerental.exception.ResourceNotFoundException;
import com.axity.vehiclerental.repository.VehicleCategoryRepository;
import com.axity.vehiclerental.repository.VehicleRepository;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Service
@Transactional
public class VehicleService {

    private final VehicleRepository vehicleRepository;
    private final VehicleCategoryRepository categoryRepository;

    public VehicleService(VehicleRepository vehicleRepository,
                          VehicleCategoryRepository categoryRepository) {
        this.vehicleRepository = vehicleRepository;
        this.categoryRepository = categoryRepository;
    }

    @Transactional(readOnly = true)
    public PageResponse<VehicleResponse> list(String search, Long categoryId,
                                              VehicleStatus status,
                                              boolean includeInactive,
                                              Pageable pageable) {
        String term = blankToNull(search);
        Specification<Vehicle> specification = (root, query, criteriaBuilder) -> {
            if (query != null && Long.class != query.getResultType()) {
                root.fetch("category", JoinType.LEFT);
            }
            List<Predicate> predicates = new ArrayList<>();
            if (!includeInactive) {
                predicates.add(criteriaBuilder.isTrue(root.get("active")));
            }
            if (categoryId != null) {
                predicates.add(criteriaBuilder.equal(
                        root.get("category").get("id"), categoryId));
            }
            if (status != null) {
                predicates.add(criteriaBuilder.equal(root.get("status"), status));
            }
            if (term != null) {
                String pattern = "%" + term.toLowerCase(Locale.ROOT) + "%";
                predicates.add(criteriaBuilder.or(
                        criteriaBuilder.like(
                                criteriaBuilder.lower(root.get("brand")), pattern),
                        criteriaBuilder.like(
                                criteriaBuilder.lower(root.get("model")), pattern),
                        criteriaBuilder.like(
                                criteriaBuilder.lower(root.get("licensePlate")), pattern)));
            }
            return criteriaBuilder.and(predicates.toArray(new Predicate[0]));
        };
        return PageResponse.from(
                vehicleRepository.findAll(specification, pageable)
                        .map(this::toResponse));
    }

    @Transactional(readOnly = true)
    public VehicleResponse getById(Long id) {
        return toResponse(findById(id));
    }

    public VehicleResponse create(VehicleRequest request) {
        VehicleCategory category = findActiveCategory(request.categoryId());
        String licensePlate = normalizePlate(request.licensePlate());
        if (vehicleRepository.existsByLicensePlateIgnoreCase(licensePlate)) {
            throw new BusinessRuleException(
                    "Ya existe un vehículo con las placas '" + licensePlate + "'");
        }
        VehicleStatus status = request.status() != null
                ? request.status() : VehicleStatus.AVAILABLE;
        validateManualStatus(status);

        Vehicle vehicle = new Vehicle(
                category,
                request.brand().trim(),
                request.model().trim(),
                request.modelYear(),
                licensePlate,
                trimOrNull(request.color()),
                request.dailyRate(),
                status,
                trimOrNull(request.conditionNotes()));
        return toResponse(vehicleRepository.save(vehicle));
    }

    public VehicleResponse update(Long id, VehicleRequest request) {
        Vehicle vehicle = findById(id);
        if (vehicle.getStatus() == VehicleStatus.RENTED) {
            throw new BusinessRuleException(
                    "Un vehículo rentado no puede modificarse hasta su devolución");
        }
        VehicleCategory category = findActiveCategory(request.categoryId());
        String licensePlate = normalizePlate(request.licensePlate());
        if (vehicleRepository.existsByLicensePlateIgnoreCaseAndIdNot(licensePlate, id)) {
            throw new BusinessRuleException(
                    "Ya existe un vehículo con las placas '" + licensePlate + "'");
        }
        VehicleStatus status = request.status() != null
                ? request.status() : vehicle.getStatus();
        validateManualStatus(status);

        vehicle.update(
                category,
                request.brand().trim(),
                request.model().trim(),
                request.modelYear(),
                licensePlate,
                trimOrNull(request.color()),
                request.dailyRate(),
                status,
                trimOrNull(request.conditionNotes()));
        return toResponse(vehicleRepository.save(vehicle));
    }

    // Borrado lógico; un vehículo rentado no puede desactivarse.
    public void delete(Long id) {
        Vehicle vehicle = findById(id);
        if (vehicle.getStatus() == VehicleStatus.RENTED) {
            throw new BusinessRuleException(
                    "Un vehículo rentado no puede desactivarse");
        }
        vehicle.deactivate();
        vehicleRepository.save(vehicle);
    }

    // RENTED solo lo asigna el flujo de renta, nunca el CRUD.
    private void validateManualStatus(VehicleStatus status) {
        if (status == VehicleStatus.RENTED) {
            throw new BusinessRuleException(
                    "El estado RENTED solo se asigna al crear una renta");
        }
    }

    private VehicleCategory findActiveCategory(Long categoryId) {
        VehicleCategory category = categoryRepository.findById(categoryId)
                .orElseThrow(() -> new ResourceNotFoundException("Categoría", categoryId));
        if (!category.isActive()) {
            throw new BusinessRuleException("La categoría está desactivada");
        }
        return category;
    }

    private Vehicle findById(Long id) {
        return vehicleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Vehículo", id));
    }

    private VehicleResponse toResponse(Vehicle vehicle) {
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

    private String normalizePlate(String licensePlate) {
        return licensePlate.trim().toUpperCase(Locale.ROOT);
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private String trimOrNull(String value) {
        return blankToNull(value);
    }
}
