
package za.co.kgosix.learn.controller;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import za.co.kgosix.learn.dto.CreateLogbookEntryRequest;
import za.co.kgosix.learn.dto.LogbookAuditEventResponse;
import za.co.kgosix.learn.dto.LogbookEntryResponse;
import za.co.kgosix.learn.dto.RejectLogbookEntryRequest;
import za.co.kgosix.learn.dto.UpdateLogbookEntryRequest;
import za.co.kgosix.learn.entity.LogbookEntry;
import za.co.kgosix.learn.service.LogbookService;

import java.util.List;

@RestController
@RequestMapping("/api/logbook-entries")
public class LogbookController {

    private final LogbookService logbookService;

    public LogbookController(LogbookService logbookService) {
        this.logbookService = logbookService;
    }

    // =========================================================
    // CREATE LOGBOOK ENTRY
    // =========================================================

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public LogbookEntryResponse createEntry(
            @Valid @RequestBody CreateLogbookEntryRequest request
    ) {

        LogbookEntry entry = logbookService.createEntry(request);

        return LogbookEntryResponse.fromEntity(entry);
    }

    // =========================================================
    // VIEW LOGBOOK ENTRIES
    // =========================================================

    @GetMapping("/internship/{internshipId}")
    public List<LogbookEntryResponse> getEntriesForInternship(
            @PathVariable Long internshipId
    ) {

        return logbookService
                .getEntriesForInternship(internshipId)
                .stream()
                .map(LogbookEntryResponse::fromEntity)
                .toList();
    }

    // =========================================================
    // VIEW LOGBOOK AUDIT HISTORY
    // =========================================================

    @GetMapping("/{entryId}/audit-history")
    public List<LogbookAuditEventResponse> getAuditHistory(
            @PathVariable Long entryId
    ) {

        return logbookService.getAuditHistory(entryId);
    }

    // =========================================================
    // UPDATE DRAFT OR REJECTED LOGBOOK ENTRY
    // =========================================================

    @PutMapping("/{entryId}")
    public LogbookEntryResponse updateEntry(
            @PathVariable Long entryId,
            @Valid @RequestBody UpdateLogbookEntryRequest request
    ) {

        LogbookEntry entry = logbookService.updateEntry(
                entryId,
                request.activities(),
                request.hoursWorked(),
                request.version()
        );

        return LogbookEntryResponse.fromEntity(entry);
    }

    // =========================================================
    // SUBMIT LOGBOOK ENTRY
    // =========================================================

    @PostMapping("/{entryId}/submit")
    public LogbookEntryResponse submitEntry(
            @PathVariable Long entryId
    ) {

        LogbookEntry entry = logbookService.submitEntry(entryId);

        return LogbookEntryResponse.fromEntity(entry);
    }

    // =========================================================
    // APPROVE LOGBOOK ENTRY
    // =========================================================

    @PostMapping("/{entryId}/approve")
    public LogbookEntryResponse approveEntry(
            @PathVariable Long entryId
    ) {

        LogbookEntry entry = logbookService.approveEntry(entryId);

        return LogbookEntryResponse.fromEntity(entry);
    }

    // =========================================================
    // REJECT LOGBOOK ENTRY
    // =========================================================

    @PostMapping("/{entryId}/reject")
    public LogbookEntryResponse rejectEntry(
            @PathVariable Long entryId,
            @Valid @RequestBody RejectLogbookEntryRequest request
    ) {

        LogbookEntry entry = logbookService.rejectEntry(
                entryId,
                request.feedback()
        );

        return LogbookEntryResponse.fromEntity(entry);
    }
}
