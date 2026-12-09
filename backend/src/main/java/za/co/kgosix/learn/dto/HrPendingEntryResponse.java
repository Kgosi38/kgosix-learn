package za.co.kgosix.learn.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record HrPendingEntryResponse(Long entryId, Long internshipId, String internshipTitle, Long internId, String internName, LocalDate entryDate, String activities, BigDecimal hoursWorked) {}
