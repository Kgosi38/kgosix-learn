package za.co.kgosix.learn.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import za.co.kgosix.learn.entity.LogbookHrReview;

public interface LogbookHrReviewRepository extends JpaRepository<LogbookHrReview, Long> {
    List<LogbookHrReview> findByLogbookEntryIdOrderByCreatedAtAscIdAsc(Long entryId);
    Optional<LogbookHrReview> findFirstByLogbookEntryIdOrderByCreatedAtDescIdDesc(Long entryId);
    List<LogbookHrReview> findByLogbookEntryIdInOrderByCreatedAtDescIdDesc(List<Long> entryIds);
}
