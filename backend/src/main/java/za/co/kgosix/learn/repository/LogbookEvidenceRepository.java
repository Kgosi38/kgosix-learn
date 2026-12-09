package za.co.kgosix.learn.repository;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import za.co.kgosix.learn.entity.LogbookEvidence;
public interface LogbookEvidenceRepository extends JpaRepository<LogbookEvidence,Long>{
 List<LogbookEvidence> findByLogbookEntryIdOrderByCreatedAtAsc(Long entryId);
 long countByLogbookEntryId(Long entryId);
}
