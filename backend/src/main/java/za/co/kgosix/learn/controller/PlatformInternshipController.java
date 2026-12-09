package za.co.kgosix.learn.controller;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.data.domain.Sort;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import za.co.kgosix.learn.dto.PlatformInternshipResponse;
import za.co.kgosix.learn.enums.InternshipStatus;
import za.co.kgosix.learn.service.PlatformInternshipService;

@RestController
@RequestMapping("/api/platform/internships")
public class PlatformInternshipController {

    private final PlatformInternshipService platformInternshipService;

    public PlatformInternshipController(
            PlatformInternshipService platformInternshipService
    ) {
        this.platformInternshipService = platformInternshipService;
    }

    @GetMapping
    public Page<PlatformInternshipResponse> getInternships(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) InternshipStatus status,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC)
            Pageable pageable
    ) {
        return platformInternshipService.getInternships(
                search,
                status,
                pageable
        );
    }
}
