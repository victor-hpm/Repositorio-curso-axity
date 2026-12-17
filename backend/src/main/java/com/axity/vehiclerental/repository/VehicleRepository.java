package com.axity.vehiclerental.repository;

import com.axity.vehiclerental.entity.Vehicle;
import com.axity.vehiclerental.entity.VehicleStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;

public interface VehicleRepository
        extends JpaRepository<Vehicle, Long>, JpaSpecificationExecutor<Vehicle> {

    boolean existsByLicensePlateIgnoreCase(String licensePlate);

    boolean existsByLicensePlateIgnoreCaseAndIdNot(String licensePlate, Long id);

    boolean existsByCategoryIdAndActiveTrue(Long categoryId);

    long countByStatusAndActiveTrue(VehicleStatus status);

    List<Vehicle> findByStatusAndActiveTrueOrderByBrandAscModelAsc(
            VehicleStatus status);
}
