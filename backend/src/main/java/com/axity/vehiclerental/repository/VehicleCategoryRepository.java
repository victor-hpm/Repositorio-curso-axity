package com.axity.vehiclerental.repository;

import com.axity.vehiclerental.entity.VehicleCategory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface VehicleCategoryRepository
        extends JpaRepository<VehicleCategory, Long>,
        JpaSpecificationExecutor<VehicleCategory> {

    boolean existsByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCaseAndIdNot(String name, Long id);
}
