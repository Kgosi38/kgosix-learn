package za.co.kgosix.learn.dto;
import java.time.OffsetDateTime;
import za.co.kgosix.learn.entity.LogbookEvidence;
public record LogbookEvidenceResponse(Long id,Long logbookEntryId,String originalFilename,String contentType,Long sizeBytes,OffsetDateTime createdAt){
 public static LogbookEvidenceResponse from(LogbookEvidence e){return new LogbookEvidenceResponse(e.getId(),e.getLogbookEntryId(),e.getOriginalFilename(),e.getContentType(),e.getSizeBytes(),e.getCreatedAt());}
}
