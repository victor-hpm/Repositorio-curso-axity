package com.axity.vehiclerental.service;

import com.axity.vehiclerental.dto.PageResponse;
import com.axity.vehiclerental.dto.VehicleCategoryRequest;
import com.axity.vehiclerental.dto.VehicleCategoryResponse;
import com.axity.vehiclerental.entity.VehicleCategory;
import com.axity.vehiclerental.exception.BusinessRuleException;
import com.axity.vehiclerental.exception.ResourceNotFoundException;
import com.axity.vehiclerental.repository.VehicleCategoryRepository;
import com.axity.vehiclerental.repository.VehicleRepository;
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
public class VehicleCategoryService {

    private final VehicleCategoryRepository categoryRepository;
    private final VehicleRepository vehicleRepository;

    public VehicleCategoryService(VehicleCategoryRepository categoryRepository,
                                  VehicleRepository vehicleRepository) {
        this.categoryRepository = categoryRepository;
        this.vehicleRepository = vehicleRepository;
    }

    @Transactional(readOnly = true)
    public PageResponse<VehicleCategoryResponse> list(String search,
                                                      boolean includeInactive,
                                                      Pageable pageable) {
        String term = blankToNull(search);
        Specification<VehicleCategory> specification = (root, query, criteriaBuilder) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (!includeInactive) {
                predicates.add(criteriaBuilder.isTrue(root.get("active")));
            }
            if (term != null) {
                String pattern = "%" + term.toLowerCase(Locale.ROOT) + "%";
                predicates.add(criteriaBuilder.like(
                        criteriaBuilder.lower(root.get("name")), pattern));
            }
            return criteriaBuilder.and(predicates.toArray(new Predicate[0]));
        };
        return PageResponse.from(
                categoryRepository.findAll(specification, pageable)
                        .map(this::toResponse));
    }

    @Transactional(readOnly = true)
    public VehicleCategoryResponse getById(Long id) {
        return toResponse(findById(id));
    }

    public VehicleCategoryResponse create(VehicleCategoryRequest request) {
        String name = request.name().trim();
        if (categoryRepository.existsByNameIgnoreCase(name)) {
            throw new BusinessRuleException(
                    "Ya existe una categoría con el nombre '" + name + "'");
        }
        VehicleCategory category = new VehicleCategory(name, trimOrNull(request.description()));
        return toResponse(categoryRepository.save(category));
    }

    public VehicleCategoryResponse update(Long id, VehicleCategoryRequest request) {
        VehicleCategory category = findById(id);
        String name = request.name().trim();
        if (categoryRepository.existsByNameIgnoreCaseAndIdNot(name, id)) {
            throw new BusinessRuleException(
                    "Ya existe una categoría con el nombre '" + name + "'");
        }
        category.update(name, trimOrNull(request.description()));
        return toResponse(categoryRepository.save(category));
    }

    // Borrado lógico; no se desactiva si tiene vehículos activos.
    public void delete(Long id) {
        VehicleCategory category = findById(id);
        if (vehicleRepository.existsByCategoryIdAndActiveTrue(id)) {
            throw new BusinessRuleException(
                    "La categoría tiene vehículos activos y no puede desactivarse");
        }
        category.deactivate();
        categoryRepository.save(category);
    }

    private VehicleCategory findById(Long id) {
        return categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Categoría", id));
    }

    private VehicleCategoryResponse toResponse(VehicleCategory category) {
        return new VehicleCategoryResponse(
                category.getId(),
                category.getName(),
                category.getDescription(),
                category.isActive(),
                category.getCreatedAt(),
                category.getUpdatedAt());
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private String trimOrNull(String value) {
        return blankToNull(value);
    }
}
