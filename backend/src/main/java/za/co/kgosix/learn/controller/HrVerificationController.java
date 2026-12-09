package za.co.kgosix.learn.controller;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import za.co.kgosix.learn.dto.*;
import za.co.kgosix.learn.service.HrVerificationService;

@RestController
@RequestMapping("/api/hr")
public class HrVerificationController {
    private final HrVerificationService service;
    public HrVerificationController(HrVerificationService service) { this.service=service; }
    @GetMapping("/pending") public List<HrPendingEntryResponse> pending() { return service.pending(); }
    @PostMapping("/logbook-entries/{entryId}/review") @ResponseStatus(HttpStatus.CREATED)
    public HrReviewResponse review(@PathVariable Long entryId, @Valid @RequestBody HrReviewRequest request) { return service.review(entryId,request); }
    @GetMapping("/logbook-entries/{entryId}/history") public List<HrReviewResponse> history(@PathVariable Long entryId) { return service.history(entryId); }
}
