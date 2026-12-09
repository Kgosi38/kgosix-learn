package za.co.kgosix.learn.controller;

import java.time.YearMonth;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import za.co.kgosix.learn.service.StipendPaymentExportService;

@RestController
@RequestMapping("/api/stipends")
public class StipendExportController {

    private final StipendPaymentExportService service;

    public StipendExportController(StipendPaymentExportService service) {
        this.service = service;
    }

    @GetMapping(value = "/payments/export", produces = "text/csv")
    public ResponseEntity<byte[]> export(@RequestParam String month) {
        final YearMonth requestedMonth;
        try {
            requestedMonth = YearMonth.parse(month);
        } catch (RuntimeException exception) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Month must use YYYY-MM format"
            );
        }

        byte[] body = service.exportMonth(requestedMonth.toString());
        String filename = "worktrail-stipend-register-"
                + requestedMonth + ".csv";

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType("text/csv; charset=UTF-8"))
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=" + filename
                )
                .body(body);
    }
}
