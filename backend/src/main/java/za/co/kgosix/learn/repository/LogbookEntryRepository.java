
package za.co.kgosix.learn.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import za.co.kgosix.learn.entity.LogbookEntry;
import za.co.kgosix.learn.enums.LogbookStatus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface LogbookEntryRepository
        extends JpaRepository<LogbookEntry, Long> {

    // =========================================================
    // FIND ALL ENTRIES FOR AN INTERNSHIP
    // =========================================================

    List<LogbookEntry> findByInternshipIdOrderByEntryDateDesc(
            Long internshipId
    );

    // =========================================================
    // FIND ENTRY BY INTERNSHIP AND DATE
    // =========================================================

    Optional<LogbookEntry> findByInternshipIdAndEntryDate(
            Long internshipId,
            LocalDate entryDate
    );

    // =========================================================
    // CHECK FOR DUPLICATE ENTRY DATES
    // =========================================================

    boolean existsByInternshipIdAndEntryDate(
            Long internshipId,
            LocalDate entryDate
    );

    // =========================================================
    // FIND ENTRIES BY STATUS
    // =========================================================

    List<LogbookEntry> findByInternshipIdAndStatusOrderByEntryDateDesc(
            Long internshipId,
            LogbookStatus status
    );

    // =========================================================
    // CHECK FOR ENTRIES WITH A SPECIFIC STATUS
    // Used to block internship completion when approvals are pending.
    // =========================================================

    boolean existsByInternshipIdAndStatus(
            Long internshipId,
            LogbookStatus status
    );

    // =========================================================
    // CALCULATE TOTAL HOURS BY STATUS
    // =========================================================

    @Query("""
            SELECT COALESCE(SUM(e.hoursWorked), 0)
            FROM LogbookEntry e
            WHERE e.internshipId = :internshipId
              AND e.status = :status
            """)
    BigDecimal sumHoursByInternshipIdAndStatus(
            @Param("internshipId") Long internshipId,
            @Param("status") LogbookStatus status
    );

    // =========================================================
    // MONTHLY PDF REPORT: FIND ENTRIES IN DATE RANGE
    // =========================================================

    List<LogbookEntry>
    findByInternshipIdAndEntryDateGreaterThanEqualAndEntryDateLessThanOrderByEntryDateAsc(
            Long internshipId,
            LocalDate startDate,
            LocalDate endDateExclusive
    );
}
