package com.axity.vehiclerental.repository;

import com.axity.vehiclerental.entity.Rental;
import com.axity.vehiclerental.entity.RentalStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDate;

public interface RentalRepository
        extends JpaRepository<Rental, Long>, JpaSpecificationExecutor<Rental> {

    boolean existsByVehicleIdAndStatusAndStartDateLessThanEqualAndPlannedEndDateGreaterThanEqual(
            Long vehicleId, RentalStatus status,
            LocalDate plannedEndDate, LocalDate startDate);

    long countByStartDateBetween(LocalDate from, LocalDate to);

    long countByStatusAndStartDateBetween(
            RentalStatus status, LocalDate from, LocalDate to);

    @Query("""
            SELECT COALESCE(SUM(r.totalAmount), 0)
            FROM Rental r
            WHERE r.status = :status
              AND r.startDate BETWEEN :from AND :to
            """)
    BigDecimal sumTotalAmountByStatusAndStartDateBetween(
            @Param("status") RentalStatus status,
            @Param("from") LocalDate from,
            @Param("to") LocalDate to);

    @Query("""
            SELECT COALESCE(SUM(r.billedDays), 0)
            FROM Rental r
            WHERE r.status <> :excludedStatus
              AND r.startDate BETWEEN :from AND :to
            """)
    long sumBilledDaysExcludingStatusAndStartDateBetween(
            @Param("excludedStatus") RentalStatus excludedStatus,
            @Param("from") LocalDate from,
            @Param("to") LocalDate to);
}
