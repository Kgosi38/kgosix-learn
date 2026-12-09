package za.co.kgosix.learn.service;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.Iterator;
import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.GetObjectPresignRequest;

import za.co.kgosix.learn.dto.EvidenceDownloadResponse;
import za.co.kgosix.learn.dto.LogbookEvidenceResponse;
import za.co.kgosix.learn.entity.Internship;
import za.co.kgosix.learn.entity.LogbookEntry;
import za.co.kgosix.learn.entity.LogbookEvidence;
import za.co.kgosix.learn.entity.User;
import za.co.kgosix.learn.enums.LogbookStatus;
import za.co.kgosix.learn.enums.UserRole;
import za.co.kgosix.learn.repository.InternshipRepository;
import za.co.kgosix.learn.repository.LogbookEntryRepository;
import za.co.kgosix.learn.repository.LogbookEvidenceRepository;
import za.co.kgosix.learn.repository.UserRepository;

@Service
public class LogbookEvidenceService {

    private static final long MAX_FILE_SIZE = 5L * 1024 * 1024;
    private static final long MAX_FILES_PER_ENTRY = 5;

    private final UserRepository users;
    private final InternshipRepository internships;
    private final LogbookEntryRepository entries;
    private final LogbookEvidenceRepository evidence;
    private final ObjectProvider<S3Client> s3Provider;
    private final ObjectProvider<S3Presigner> presignerProvider;
    private final String bucket;
    private final boolean storageEnabled;

    public LogbookEvidenceService(
            UserRepository users,
            InternshipRepository internships,
            LogbookEntryRepository entries,
            LogbookEvidenceRepository evidence,
            ObjectProvider<S3Client> s3Provider,
            ObjectProvider<S3Presigner> presignerProvider,
            @Value("${worktrail.storage.bucket:}") String bucket,
            @Value("${worktrail.storage.enabled:false}") boolean storageEnabled
    ) {
        this.users = users;
        this.internships = internships;
        this.entries = entries;
        this.evidence = evidence;
        this.s3Provider = s3Provider;
        this.presignerProvider = presignerProvider;
        this.bucket = bucket;
        this.storageEnabled = storageEnabled;
    }

    @Transactional
    public LogbookEvidenceResponse upload(Long entryId, MultipartFile file) {
        User actor = currentUser();
        S3Client s3 = s3Provider.getIfAvailable();

        if (!storageEnabled || s3 == null) {
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Private evidence storage is not configured yet"
            );
        }

        if (file == null || file.isEmpty() || file.getSize() > MAX_FILE_SIZE) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Choose an image smaller than 5 MB"
            );
        }

        LogbookEntry entry = entries.findByIdForUpdate(entryId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Logbook entry not found"
                ));

        Internship internship = internships.findById(entry.getInternshipId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Internship not found"
                ));

        boolean isAssignedIntern = actor.getRole() == UserRole.INTERN
                && Objects.equals(internship.getInternId(), actor.getId())
                && Objects.equals(
                        internship.getOrganisationId(), actor.getOrganisationId()
                );

        if (!isAssignedIntern) {
            throw new AccessDeniedException(
                    "Only the assigned intern can upload evidence"
            );
        }

        if (entry.getStatus() != LogbookStatus.DRAFT
                && entry.getStatus() != LogbookStatus.REJECTED
                && entry.getStatus() != LogbookStatus.HR_REJECTED) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Evidence can only be added to draft or rejected entries"
            );
        }

        if (evidence.countByLogbookEntryId(entryId) >= MAX_FILES_PER_ENTRY) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "A logbook entry can have up to five evidence images"
            );
        }

        String contentType = detectImage(file);
        String objectKey = "logbook/" + internship.getOrganisationId()
                + "/" + entryId + "/" + UUID.randomUUID();
        String filename = safeFilename(file.getOriginalFilename());

        try {
            byte[] bytes = file.getBytes();

            s3.putObject(
                    PutObjectRequest.builder()
                            .bucket(bucket)
                            .key(objectKey)
                            .contentType(contentType)
                            .contentLength((long) bytes.length)
                            .build(),
                    RequestBody.fromBytes(bytes)
            );

            try {
                LogbookEvidence saved = evidence.saveAndFlush(
                        new LogbookEvidence(
                                entryId,
                                actor.getId(),
                                objectKey,
                                filename,
                                contentType,
                                bytes.length
                        )
                );
                return LogbookEvidenceResponse.from(saved);
            } catch (RuntimeException exception) {
                s3.deleteObject(DeleteObjectRequest.builder()
                        .bucket(bucket)
                        .key(objectKey)
                        .build());
                throw exception;
            }
        } catch (IOException exception) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Unable to read uploaded image"
            );
        }
    }

    @Transactional(readOnly = true)
    public List<LogbookEvidenceResponse> list(Long entryId) {
        User actor = currentUser();
        Internship internship = getInternshipForEntry(entryId);

        if (!canView(actor, internship)) {
            throw new AccessDeniedException(
                    "You cannot view evidence for this entry"
            );
        }

        return evidence.findByLogbookEntryIdOrderByCreatedAtAsc(entryId)
                .stream()
                .map(LogbookEvidenceResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public EvidenceDownloadResponse download(Long evidenceId) {
        User actor = currentUser();

        LogbookEvidence item = evidence.findById(evidenceId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Evidence not found"
                ));

        Internship internship = getInternshipForEntry(
                item.getLogbookEntryId()
        );

        if (!canView(actor, internship)) {
            throw new AccessDeniedException(
                    "You cannot download this evidence"
            );
        }

        S3Presigner presigner = presignerProvider.getIfAvailable();
        if (!storageEnabled || presigner == null) {
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Private evidence storage is not configured yet"
            );
        }

        GetObjectRequest getObjectRequest = GetObjectRequest.builder()
                .bucket(bucket)
                .key(item.getObjectKey())
                .responseContentDisposition(
                        "inline; filename=\"" + safeFilename(
                                item.getOriginalFilename()
                        ) + "\""
                )
                .build();

        var presignedRequest = presigner.presignGetObject(
                GetObjectPresignRequest.builder()
                        .signatureDuration(Duration.ofMinutes(5))
                        .getObjectRequest(getObjectRequest)
                        .build()
        );

        return new EvidenceDownloadResponse(
                presignedRequest.url().toString(),
                300
        );
    }

    private Internship getInternshipForEntry(Long entryId) {
        LogbookEntry entry = entries.findById(entryId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Logbook entry not found"
                ));

        return internships.findById(entry.getInternshipId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Internship not found"
                ));
    }

    private boolean canView(User actor, Internship internship) {
        return switch (actor.getRole()) {
            case PLATFORM_ADMIN -> true;
            case ADMIN, HR -> Objects.equals(
                    internship.getOrganisationId(), actor.getOrganisationId()
            );
            case SUPERVISOR -> Objects.equals(
                    internship.getSupervisorId(), actor.getId()
            ) && Objects.equals(
                    internship.getOrganisationId(), actor.getOrganisationId()
            );
            case INTERN -> Objects.equals(
                    internship.getInternId(), actor.getId()
            ) && Objects.equals(
                    internship.getOrganisationId(), actor.getOrganisationId()
            );
        };
    }

    private User currentUser() {
        Authentication authentication = SecurityContextHolder
                .getContext()
                .getAuthentication();

        if (authentication == null || !authentication.isAuthenticated()) {
            throw new AccessDeniedException("Authentication required");
        }

        return users.findByEmailIgnoreCase(authentication.getName())
                .orElseThrow(() -> new AccessDeniedException("User not found"));
    }

    private String safeFilename(String originalFilename) {
        String filename = originalFilename == null
                ? "evidence"
                : originalFilename
                        .replace("\\", "_")
                        .replace("/", "_")
                        .replace("\"", "_")
                        .replaceAll("[\\r\\n\\p{Cntrl}]", "_")
                        .trim();

        if (filename.isBlank()) {
            filename = "evidence";
        }

        return filename.length() > 255
                ? filename.substring(filename.length() - 255)
                : filename;
    }

    private String detectImage(MultipartFile file) {
        try {
            byte[] bytes = file.getBytes();
            if (bytes.length < 12) {
                throw new IOException("Invalid image header");
            }

            String contentType;
            if ((bytes[0] & 0xFF) == 0xFF
                    && (bytes[1] & 0xFF) == 0xD8
                    && (bytes[2] & 0xFF) == 0xFF) {
                contentType = "image/jpeg";
            } else if ((bytes[0] & 0xFF) == 0x89
                    && bytes[1] == 0x50
                    && bytes[2] == 0x4E
                    && bytes[3] == 0x47) {
                contentType = "image/png";
            } else {
                throw new IOException("Unsupported image format");
            }

            try (ImageInputStream imageInput = ImageIO.createImageInputStream(
                    new ByteArrayInputStream(bytes)
            )) {
                if (imageInput == null) {
                    throw new IOException("Unable to read image");
                }

                Iterator<ImageReader> readers = ImageIO.getImageReaders(imageInput);
                if (!readers.hasNext()) {
                    throw new IOException("Unsupported image data");
                }

                ImageReader reader = readers.next();
                try {
                    reader.setInput(imageInput, true, true);
                    int width = reader.getWidth(0);
                    int height = reader.getHeight(0);
                    if (width < 1 || height < 1 || width > 4000 || height > 4000) {
                        throw new IOException("Image dimensions exceed the limit");
                    }

                    BufferedImage decoded = reader.read(0);
                    if (decoded == null) {
                        throw new IOException("Image could not be decoded");
                    }
                } finally {
                    reader.dispose();
                }
            }

            return contentType;
        } catch (IOException exception) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Only valid JPEG or PNG images up to 4,000 pixels per side are accepted"
            );
        }
    }
}
