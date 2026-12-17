package com.axity.vehiclerental.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record ReportSummaryResponse(
        LocalDate from,
        LocalDate to,
        long totalRentals,
        long activeRentals,
        long returnedRentals,
        long cancelledRentals,
        long billedDays,
        BigDecimal returnedRevenue,
        BigDecimal activeProjectedAmount) {
}
