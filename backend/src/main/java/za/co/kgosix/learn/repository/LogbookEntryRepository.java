
package za.co.kgosix.learn.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import za.co.kgosix.learn.entity.LogbookEntry;
import za.co.kgosix.learn.enums.LogbookStatus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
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
    // =========================================================

    boolean existsByInternshipIdAndStatus(
            Long internshipId,
            LogbookStatus status
    );

    // =========================================================
    // FIND OVERDUE SUPERVISOR APPROVALS
    // =========================================================

    @Query("""
            SELECT e
            FROM LogbookEntry e
            WHERE e.status = :status
              AND e.submittedAt IS NOT NULL
              AND e.submittedAt <= :cutoff
            ORDER BY e.submittedAt ASC
            """)
    List<LogbookEntry> findEntriesAwaitingApprovalSince(
            @Param("status") LogbookStatus status,
            @Param("cutoff") OffsetDateTime cutoff
    );

    // =========================================================
    // FIND ALL ENTRIES WITH A GIVEN STATUS
    // =========================================================

    List<LogbookEntry> findByStatus(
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
