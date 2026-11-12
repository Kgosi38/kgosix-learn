
package za.co.kgosix.learn.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import za.co.kgosix.learn.entity.LogbookEntry;
import za.co.kgosix.learn.enums.LogbookStatus;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface LogbookEntryRepository
        extends JpaRepository<LogbookEntry, Long> {

    List<LogbookEntry> findByInternshipIdOrderByEntryDateDesc(
            Long internshipId
    );

    Optional<LogbookEntry> findByInternshipIdAndEntryDate(
            Long internshipId,
            LocalDate entryDate
    );

    boolean existsByInternshipIdAndEntryDate(
            Long internshipId,
            LocalDate entryDate
    );

    List<LogbookEntry> findByInternshipIdAndStatusOrderByEntryDateDesc(
            Long internshipId,
            LogbookStatus status
    );
}
