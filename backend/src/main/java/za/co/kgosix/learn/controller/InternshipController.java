
package za.co.kgosix.learn.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import za.co.kgosix.learn.dto.CreateInternshipRequest;
import za.co.kgosix.learn.entity.Internship;
import za.co.kgosix.learn.service.InternshipService;

import java.util.List;

@RestController
@RequestMapping("/api/internships")
public class InternshipController {

    private final InternshipService internshipService;

    public InternshipController(InternshipService internshipService) {
        this.internshipService = internshipService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Internship createInternship(
            @Valid @RequestBody CreateInternshipRequest request) {
        return internshipService.createInternship(request);
    }

    @GetMapping("/mine")
    public List<Internship> getMyInternships() {
        return internshipService.getMyInternships();
    }
}
