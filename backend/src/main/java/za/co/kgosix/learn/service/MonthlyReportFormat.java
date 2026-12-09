package za.co.kgosix.learn.service;

import org.springframework.http.MediaType;

public enum MonthlyReportFormat {
    PDF("pdf", "application/pdf"),
    DOCX("docx", "application/vnd.openxmlformats-officedocument.wordprocessingml.document"),
    XLSX("xlsx", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"),
    CSV("csv", "text/csv; charset=UTF-8");

    private final String extension;
    private final String contentType;

    MonthlyReportFormat(String extension, String contentType) {
        this.extension = extension;
        this.contentType = contentType;
    }

    public String extension() {
        return extension;
    }

    public MediaType mediaType() {
        return MediaType.parseMediaType(contentType);
    }

    public static MonthlyReportFormat from(String value) {
        if (value == null || value.isBlank()) {
            return PDF;
        }
        return switch (value.trim().toLowerCase()) {
            case "pdf" -> PDF;
            case "docx", "word" -> DOCX;
            case "xlsx", "excel" -> XLSX;
            case "csv" -> CSV;
            default -> throw new IllegalArgumentException("Unsupported report format");
        };
    }
}
