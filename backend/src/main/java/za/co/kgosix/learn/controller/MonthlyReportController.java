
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

@RestController
@RequestMapping("/api/reports")
public class MonthlyReportController {

    private final MonthlyReportService monthlyReportService;

    public MonthlyReportController(
            MonthlyReportService monthlyReportService
    ) {
        this.monthlyReportService = monthlyReportService;
    }

    @GetMapping(
            value = "/internships/{internshipId}/monthly",
            produces = MediaType.APPLICATION_PDF_VALUE
    )
    public ResponseEntity<byte[]> downloadMonthlyReport(
            @PathVariable Long internshipId,
            @RequestParam int year,
            @RequestParam int month
    ) {

        byte[] pdf = monthlyReportService.generateMonthlyReport(
                internshipId,
                year,
                month
        );

        String filename = String.format(
                "WorkTrail-Monthly-Report-%d-%04d-%02d.pdf",
                internshipId,
                year,
                month
        );

        ContentDisposition disposition = ContentDisposition
                .attachment()
                .filename(filename)
                .build();

        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        disposition.toString()
                )
                .header(
                        HttpHeaders.CACHE_CONTROL,
                        "no-store"
                )
                .contentLength(pdf.length)
                .body(pdf);
    }
}
