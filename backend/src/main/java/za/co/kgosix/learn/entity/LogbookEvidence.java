package za.co.kgosix.learn.entity;

import jakarta.persistence.*;
import java.time.OffsetDateTime;

@Entity @Table(name="logbook_evidence")
public class LogbookEvidence {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @Column(name="logbook_entry_id",nullable=false) private Long logbookEntryId;
 @Column(name="uploaded_by",nullable=false) private Long uploadedBy;
 @Column(name="object_key",nullable=false,unique=true,length=500) private String objectKey;
 @Column(name="original_filename",nullable=false,length=255) private String originalFilename;
 @Column(name="content_type",nullable=false,length=100) private String contentType;
 @Column(name="size_bytes",nullable=false) private Long sizeBytes;
 @Column(name="created_at",nullable=false,updatable=false) private OffsetDateTime createdAt;
 protected LogbookEvidence() {}
 public LogbookEvidence(Long entryId,Long uploader,String key,String filename,String type,long size){this.logbookEntryId=entryId;this.uploadedBy=uploader;this.objectKey=key;this.originalFilename=filename;this.contentType=type;this.sizeBytes=size;this.createdAt=OffsetDateTime.now();}
 public Long getId(){return id;} public Long getLogbookEntryId(){return logbookEntryId;} public Long getUploadedBy(){return uploadedBy;} public String getObjectKey(){return objectKey;} public String getOriginalFilename(){return originalFilename;} public String getContentType(){return contentType;} public Long getSizeBytes(){return sizeBytes;} public OffsetDateTime getCreatedAt(){return createdAt;}
}
