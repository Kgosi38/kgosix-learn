
package za.co.kgosix.learn.controller;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import za.co.kgosix.learn.dto.CreateInternshipRequest;
import za.co.kgosix.learn.dto.InternshipHoursSummaryResponse;
import za.co.kgosix.learn.dto.InternshipProgressDashboardResponse;
import za.co.kgosix.learn.dto.SupervisorInternshipResponse;
import za.co.kgosix.learn.entity.Internship;
import za.co.kgosix.learn.enums.InternshipStatus;
import za.co.kgosix.learn.service.InternshipHoursService;
import za.co.kgosix.learn.service.InternshipProgressDashboardService;
import za.co.kgosix.learn.service.InternshipService;

import java.util.List;

@RestController
@RequestMapping("/api/internships")
public class InternshipController {

    private final InternshipService internshipService;
    private final InternshipHoursService internshipHoursService;
    private final InternshipProgressDashboardService dashboardService;

    public InternshipController(
            InternshipService internshipService,
            InternshipHoursService internshipHoursService,
            InternshipProgressDashboardService dashboardService
    ) {
        this.internshipService = internshipService;
        this.internshipHoursService = internshipHoursService;
        this.dashboardService = dashboardService;
    }

    // =========================================================
    // CREATE INTERNSHIP
    // =========================================================

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Internship createInternship(
            @Valid @RequestBody CreateInternshipRequest request
    ) {
        return internshipService.createInternship(request);
    }

    // =========================================================
    // VIEW MY INTERNSHIPS
    // =========================================================

    @GetMapping("/mine")
    public List<Internship> getMyInternships() {
        return internshipService.getMyInternships();
    }

    // =========================================================
    // SUPERVISOR DASHBOARD
    // =========================================================

    @GetMapping("/supervisor-dashboard")
    public List<SupervisorInternshipResponse>
    getSupervisorDashboard() {
        return internshipService.getSupervisorInternships();
    }

    // =========================================================
    // ORGANISATION INTERNSHIP PROGRESS DASHBOARD
    // =========================================================

    @GetMapping("/progress-dashboard")
    public List<InternshipProgressDashboardResponse>
    getProgressDashboard() {
        return dashboardService.getProgressDashboard();
    }

    // =========================================================
    // INTERNSHIP HOURS SUMMARY
    // =========================================================

    @GetMapping("/{internshipId}/hours-summary")
    public InternshipHoursSummaryResponse getHoursSummary(
            @PathVariable Long internshipId
    ) {
        return internshipHoursService.getHoursSummary(internshipId);
    }

    // =========================================================
    // CHANGE INTERNSHIP STATUS
    // =========================================================

    @PatchMapping("/{internshipId}/status")
    public Internship changeInternshipStatus(
            @PathVariable Long internshipId,
            @RequestBody ChangeInternshipStatusRequest request
    ) {
        return internshipService.changeInternshipStatus(
                internshipId,
                request.status()
        );
    }

    // =========================================================
    // STATUS CHANGE REQUEST
    // =========================================================

    public record ChangeInternshipStatusRequest(
            InternshipStatus status
    ) {
    }
}
