
package za.co.kgosix.learn.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import za.co.kgosix.learn.entity.LogbookAuditEvent;

import java.util.List;

public interface LogbookAuditEventRepository
        extends JpaRepository<LogbookAuditEvent, Long> {

    List<LogbookAuditEvent>
    findByLogbookEntryIdOrderByCreatedAtAscIdAsc(
            Long logbookEntryId
    );

    List<LogbookAuditEvent>
    findByActorUserIdOrderByCreatedAtDescIdDesc(
            Long actorUserId
    );

}
