
package za.co.kgosix.learn.controller;

import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import za.co.kgosix.learn.service.MonthlyReportService;
import za.co.kgosix.learn.service.MonthlyReportFormat;

@RestController
@RequestMapping("/api/reports")
public class MonthlyReportController {

    private final MonthlyReportService monthlyReportService;

    public MonthlyReportController(
            MonthlyReportService monthlyReportService
    ) {
        this.monthlyReportService = monthlyReportService;
    }

    @GetMapping("/internships/{internshipId}/monthly")
    public ResponseEntity<byte[]> downloadMonthlyReport(
            @PathVariable Long internshipId,
            @RequestParam int year,
            @RequestParam int month,
            @RequestParam(defaultValue = "pdf") String format
    ) {
        MonthlyReportFormat reportFormat;
        try {
            reportFormat = MonthlyReportFormat.from(format);
        } catch (IllegalArgumentException exception) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.BAD_REQUEST,
                    "Unsupported report format. Choose pdf, docx, xlsx or csv."
            );
        }

        byte[] report = monthlyReportService.generateMonthlyReport(
                internshipId,
                year,
                month,
                reportFormat
        );

        String filename = String.format(
                "WorkTrail-Monthly-Report-%d-%04d-%02d.%s",
                internshipId,
                year,
                month,
                reportFormat.extension()
        );

        ContentDisposition disposition = ContentDisposition
                .attachment()
                .filename(filename)
                .build();

        return ResponseEntity.ok()
                .contentType(reportFormat.mediaType())
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        disposition.toString()
                )
                .header(
                        HttpHeaders.CACHE_CONTROL,
                        "no-store"
                )
                .contentLength(report.length)
                .body(report);
    }
}
