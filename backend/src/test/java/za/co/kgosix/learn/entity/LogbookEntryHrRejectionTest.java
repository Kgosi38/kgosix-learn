package za.co.kgosix.learn.entity;

import org.junit.jupiter.api.Test;

import za.co.kgosix.learn.enums.LogbookStatus;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class LogbookEntryHrRejectionTest {

    @Test
    void hrRejectionReturnsApprovedEntryForInternCorrection() {
        LogbookEntry entry = new LogbookEntry(
                20L,
                LocalDate.of(2026, 12, 8),
                "Completed assigned development work",
                BigDecimal.valueOf(7.5)
        );

        entry.submit();
        entry.approve();
        entry.rejectHrReview("Please attach supporting evidence");

        assertEquals(LogbookStatus.HR_REJECTED, entry.getStatus());

        entry.updateDraft(
                "Completed assigned development work and attached evidence",
                BigDecimal.valueOf(7.5)
        );

        assertEquals(LogbookStatus.DRAFT, entry.getStatus());
        assertNull(entry.getSupervisorFeedback());
    }

    @Test
    void hrRejectionRequiresFeedback() {
        LogbookEntry entry = new LogbookEntry(
                20L,
                LocalDate.of(2026, 12, 8),
                "Completed assigned development work",
                BigDecimal.valueOf(7.5)
        );
        entry.submit();
        entry.approve();

        assertThrows(
                IllegalArgumentException.class,
                () -> entry.rejectHrReview(" ")
        );
    }
}
