
package za.co.kgosix.learn.service;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.apache.pdfbox.pdmodel.graphics.state.PDExtendedGraphicsState;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.apache.poi.xwpf.usermodel.ParagraphAlignment;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.apache.poi.xwpf.usermodel.XWPFRun;
import org.apache.poi.xwpf.usermodel.XWPFTable;
import za.co.kgosix.learn.entity.Internship;
import za.co.kgosix.learn.entity.LogbookEntry;
import za.co.kgosix.learn.entity.Organisation;
import za.co.kgosix.learn.entity.User;
import za.co.kgosix.learn.enums.LogbookStatus;
import za.co.kgosix.learn.repository.InternshipRepository;
import za.co.kgosix.learn.repository.LogbookEntryRepository;
import za.co.kgosix.learn.repository.OrganisationRepository;
import za.co.kgosix.learn.repository.UserRepository;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Service
public class MonthlyReportService {

    private static final ZoneId SOUTH_AFRICA =
            ZoneId.of("Africa/Johannesburg");

    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH);

    private static final DateTimeFormatter MONTH_FORMAT =
            DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH);

    private static final DateTimeFormatter REVIEW_FORMAT =
            DateTimeFormatter.ofPattern(
                    "dd MMMM yyyy, HH:mm 'SAST'",
                    Locale.ENGLISH
            );

    private static final PDType1Font REGULAR =
            new PDType1Font(Standard14Fonts.FontName.HELVETICA);

    private static final PDType1Font BOLD =
            new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);

    private static final Color NAVY = new Color(22, 43, 67);
    private static final Color TEAL = new Color(0, 135, 145);
    private static final Color DARK = new Color(42, 52, 64);
    private static final Color MUTED = new Color(105, 119, 132);
    private static final Color PALE = new Color(239, 246, 247);
    private static final Color BORDER = new Color(220, 229, 233);

    private final InternshipRepository internshipRepository;
    private final LogbookEntryRepository logbookEntryRepository;
    private final OrganisationRepository organisationRepository;
    private final UserRepository userRepository;

    public MonthlyReportService(
            InternshipRepository internshipRepository,
            LogbookEntryRepository logbookEntryRepository,
            OrganisationRepository organisationRepository,
            UserRepository userRepository
    ) {
        this.internshipRepository = internshipRepository;
        this.logbookEntryRepository = logbookEntryRepository;
        this.organisationRepository = organisationRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public byte[] generateMonthlyReport(
            Long internshipId,
            int year,
            int month
    ) {
        return generateMonthlyReport(internshipId, year, month, MonthlyReportFormat.PDF);
    }

    @Transactional(readOnly = true)
    public byte[] generateMonthlyReport(
            Long internshipId,
            int year,
            int month,
            MonthlyReportFormat format
    ) {
        if (internshipId == null || internshipId <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid internship ID"
            );
        }

        YearMonth reportMonth;
        try {
            reportMonth = YearMonth.of(year, month);
        } catch (RuntimeException exception) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid report month or year"
            );
        }

        User actor = currentUser();

        Internship internship = internshipRepository
                .findById(internshipId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Internship not found"
                ));

        // Preserve the existing access restrictions.
        boolean allowed = switch (actor.getRole()) {
            case PLATFORM_ADMIN -> true;
            case ADMIN, HR ->
                    internship.getOrganisationId()
                            .equals(actor.getOrganisationId());
            case SUPERVISOR ->
                    internship.getSupervisorId().equals(actor.getId())
                            && internship.getOrganisationId()
                            .equals(actor.getOrganisationId());
            case INTERN ->
                    internship.getInternId().equals(actor.getId())
                            && internship.getOrganisationId()
                            .equals(actor.getOrganisationId());
        };

        if (!allowed) {
            throw new AccessDeniedException(
                    "You cannot download this internship report"
            );
        }

        User intern = userRepository
                .findById(internship.getInternId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Intern not found"
                ));

        User supervisor = userRepository
                .findById(internship.getSupervisorId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Supervisor not found"
                ));

        Organisation organisation = organisationRepository
                .findById(internship.getOrganisationId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Organisation not found"
                ));

        List<LogbookEntry> entries = logbookEntryRepository
                .findByInternshipIdAndEntryDateGreaterThanEqualAndEntryDateLessThanOrderByEntryDateAsc(
                        internshipId,
                        reportMonth.atDay(1),
                        reportMonth.plusMonths(1).atDay(1)
                );

        BigDecimal approved = total(entries, LogbookStatus.APPROVED);
        BigDecimal pending = total(entries, LogbookStatus.SUBMITTED);
        BigDecimal draft = total(entries, LogbookStatus.DRAFT);
        BigDecimal rejected = total(entries, LogbookStatus.REJECTED)
                .add(total(entries, LogbookStatus.HR_REJECTED));

        try {
            return switch (format) {
                case PDF -> renderPdf(
                        reportMonth, internship, intern, supervisor,
                        organisation, entries,
                        approved, pending, draft, rejected
                );
                case DOCX -> renderDocx(
                        reportMonth, internship, intern, supervisor,
                        organisation, entries,
                        approved, pending, draft, rejected
                );
                case XLSX -> renderXlsx(
                        reportMonth, internship, intern, supervisor,
                        organisation, entries,
                        approved, pending, draft, rejected
                );
                case CSV -> renderCsv(
                        reportMonth, internship, intern, supervisor,
                        organisation, entries,
                        approved, pending, draft, rejected
                );
            };
        } catch (IOException exception) {
            throw new IllegalStateException(
                    "Unable to generate monthly " + format.name() + " report",
                    exception
            );
        }
    }

    private BigDecimal total(
            List<LogbookEntry> entries,
            LogbookStatus status
    ) {
        return entries.stream()
                .filter(entry -> entry.getStatus() == status)
                .map(LogbookEntry::getHoursWorked)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
    }

    private byte[] renderPdf(
            YearMonth month,
            Internship internship,
            User intern,
            User supervisor,
            Organisation organisation,
            List<LogbookEntry> entries,
            BigDecimal approved,
            BigDecimal pending,
            BigDecimal draft,
            BigDecimal rejected
    ) throws IOException {

        try (PDDocument document = new PDDocument();
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {

            PdfWriter writer = new PdfWriter(document);

            writer.reportHeader(month.format(MONTH_FORMAT));

            writer.section("INTERNSHIP DETAILS");
            writer.detail("Organisation", organisation.getName());
            writer.detail("Intern", intern.getFullName());
            writer.detail("Supervisor", supervisor.getFullName());
            writer.detail("Internship", internship.getTitle());
            writer.detail(
                    "Start date",
                    internship.getStartDate().format(DATE_FORMAT)
            );
            writer.detail(
                    "End date",
                    internship.getEndDate() == null
                            ? "Not specified"
                            : internship.getEndDate().format(DATE_FORMAT)
            );

            writer.section("MONTHLY HOURS SUMMARY");

            writer.summary("Approved hours", approved.toPlainString());
            writer.summary("Pending hours", pending.toPlainString());
            writer.summary("Draft hours", draft.toPlainString());
            writer.summary("Rejected hours", rejected.toPlainString());

            BigDecimal totalRecorded = approved
                    .add(pending)
                    .add(draft)
                    .add(rejected);

            writer.summary(
                    "Total recorded hours",
                    totalRecorded.toPlainString()
            );
            writer.summary(
                    "Number of entries",
                    Integer.toString(entries.size())
            );

            writer.section("DAILY LOGBOOK ENTRIES");

            if (entries.isEmpty()) {
                writer.paragraph(
                        "No logbook entries were recorded for this month."
                );
            }

            for (LogbookEntry entry : entries) {
                writer.entryHeader(
                        entry.getEntryDate().format(DATE_FORMAT),
                        entry.getHoursWorked().toPlainString() + " hours",
                        entry.getStatus().name()
                );

                writer.paragraph(
                        "Activities: " + entry.getActivities()
                );

                if (entry.getSupervisorFeedback() != null
                        && !entry.getSupervisorFeedback().isBlank()) {
                    writer.paragraph(
                            "Supervisor feedback: "
                                    + entry.getSupervisorFeedback()
                    );
                }

                if (entry.getReviewedAt() != null) {
                    String reviewedAt = entry.getReviewedAt()
                            .atZoneSameInstant(SOUTH_AFRICA)
                            .format(REVIEW_FORMAT);

                    writer.paragraph("Reviewed: " + reviewedAt);
                }
            }

            writer.section("REPORT NOTES");

            writer.paragraph(
                    "Only approved hours count towards completed "
                            + "internship hours. Pending, draft and rejected "
                            + "hours are shown separately."
            );

            writer.paragraph(
                    "This report is generated from WorkTrail logbook "
                            + "records. It is not a digital signature or proof "
                            + "of external accreditation."
            );

            writer.finish();
            document.save(output);
            return output.toByteArray();
        }
    }

    private byte[] renderDocx(
            YearMonth month, Internship internship, User intern,
            User supervisor, Organisation organisation, List<LogbookEntry> entries,
            BigDecimal approved, BigDecimal pending, BigDecimal draft, BigDecimal rejected
    ) throws IOException {
        try (XWPFDocument document = new XWPFDocument();
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            XWPFParagraph title = document.createParagraph();
            title.setAlignment(ParagraphAlignment.CENTER);
            XWPFRun titleRun = title.createRun();
            titleRun.setText("WORKTRAIL");
            titleRun.setBold(true);
            titleRun.setFontSize(22);
            titleRun.setColor("162B43");

            XWPFParagraph subtitle = document.createParagraph();
            subtitle.setAlignment(ParagraphAlignment.CENTER);
            XWPFRun subtitleRun = subtitle.createRun();
            subtitleRun.setText("MONTHLY INTERNSHIP LOGBOOK REPORT");
            subtitleRun.setBold(true);
            subtitleRun.setColor("008791");

            addDocxHeading(document, "Reporting period: " + month.format(MONTH_FORMAT));
            addDocxHeading(document, "Internship details");
            addDocxTable(document, new String[][]{
                    {"Organisation", organisation.getName()},
                    {"Intern", intern.getFullName()},
                    {"Supervisor", supervisor.getFullName()},
                    {"Internship", internship.getTitle()},
                    {"Start date", internship.getStartDate().format(DATE_FORMAT)},
                    {"End date", internship.getEndDate() == null ? "Not specified" : internship.getEndDate().format(DATE_FORMAT)}
            });

            addDocxHeading(document, "Monthly hours summary");
            BigDecimal totalRecorded = approved.add(pending).add(draft).add(rejected);
            addDocxTable(document, new String[][]{
                    {"Approved hours", approved.toPlainString()},
                    {"Pending hours", pending.toPlainString()},
                    {"Draft hours", draft.toPlainString()},
                    {"Rejected hours", rejected.toPlainString()},
                    {"Total recorded hours", totalRecorded.toPlainString()},
                    {"Number of entries", Integer.toString(entries.size())}
            });

            addDocxHeading(document, "Daily logbook entries");
            if (entries.isEmpty()) {
                document.createParagraph().createRun().setText("No logbook entries were recorded for this month.");
            } else {
                for (LogbookEntry entry : entries) {
                    addDocxHeading(document, entry.getEntryDate().format(DATE_FORMAT)
                            + " | " + entry.getHoursWorked().toPlainString() + " hours | " + entry.getStatus().name());
                    document.createParagraph().createRun().setText("Activities: " + safeText(entry.getActivities()));
                    if (entry.getSupervisorFeedback() != null && !entry.getSupervisorFeedback().isBlank()) {
                        document.createParagraph().createRun().setText("Supervisor feedback: " + entry.getSupervisorFeedback());
                    }
                    if (entry.getReviewedAt() != null) {
                        document.createParagraph().createRun().setText("Reviewed: "
                                + entry.getReviewedAt().atZoneSameInstant(SOUTH_AFRICA).format(REVIEW_FORMAT));
                    }
                }
            }
            addDocxHeading(document, "Report notes");
            document.createParagraph().createRun().setText(
                    "Only approved hours count towards completed internship hours. Pending, draft and rejected hours are shown separately.");
            document.createParagraph().createRun().setText(
                    "This report is generated from WorkTrail logbook records. It is not a digital signature or proof of external accreditation.");
            document.write(output);
            return output.toByteArray();
        }
    }

    private void addDocxHeading(XWPFDocument document, String value) {
        XWPFParagraph paragraph = document.createParagraph();
        XWPFRun run = paragraph.createRun();
        run.setText(value);
        run.setBold(true);
        run.setColor("162B43");
        run.setFontSize(12);
    }

    private void addDocxTable(XWPFDocument document, String[][] values) {
        XWPFTable table = document.createTable(values.length, 2);
        for (int i = 0; i < values.length; i++) {
            table.getRow(i).getCell(0).setText(values[i][0]);
            table.getRow(i).getCell(1).setText(safeText(values[i][1]));
        }
    }

    private byte[] renderXlsx(
            YearMonth month, Internship internship, User intern,
            User supervisor, Organisation organisation, List<LogbookEntry> entries,
            BigDecimal approved, BigDecimal pending, BigDecimal draft, BigDecimal rejected
    ) throws IOException {
        try (XSSFWorkbook workbook = new XSSFWorkbook();
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            CellStyle headerStyle = workbook.createCellStyle();
            headerStyle.setFillForegroundColor(IndexedColors.DARK_BLUE.getIndex());
            headerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            Font headerFont = workbook.createFont();
            headerFont.setBold(true);
            headerFont.setColor(IndexedColors.WHITE.getIndex());
            headerStyle.setFont(headerFont);

            Sheet summary = workbook.createSheet("Monthly Summary");
            int rowIndex = 0;
            rowIndex = addExcelRow(summary, rowIndex, headerStyle, "WORKTRAIL MONTHLY INTERNSHIP REPORT", month.format(MONTH_FORMAT));
            rowIndex++;
            rowIndex = addExcelRow(summary, rowIndex, null, "Organisation", organisation.getName());
            rowIndex = addExcelRow(summary, rowIndex, null, "Intern", intern.getFullName());
            rowIndex = addExcelRow(summary, rowIndex, null, "Supervisor", supervisor.getFullName());
            rowIndex = addExcelRow(summary, rowIndex, null, "Internship", internship.getTitle());
            rowIndex = addExcelRow(summary, rowIndex, null, "Start date", internship.getStartDate().format(DATE_FORMAT));
            rowIndex = addExcelRow(summary, rowIndex, null, "End date", internship.getEndDate() == null ? "Not specified" : internship.getEndDate().format(DATE_FORMAT));
            rowIndex++;
            rowIndex = addExcelRow(summary, rowIndex, headerStyle, "Hours summary", "Hours");
            rowIndex = addExcelRow(summary, rowIndex, null, "Approved hours", approved.toPlainString());
            rowIndex = addExcelRow(summary, rowIndex, null, "Pending hours", pending.toPlainString());
            rowIndex = addExcelRow(summary, rowIndex, null, "Draft hours", draft.toPlainString());
            rowIndex = addExcelRow(summary, rowIndex, null, "Rejected hours", rejected.toPlainString());
            rowIndex = addExcelRow(summary, rowIndex, null, "Total recorded hours", approved.add(pending).add(draft).add(rejected).toPlainString());
            addExcelRow(summary, rowIndex, null, "Number of entries", Integer.toString(entries.size()));
            summary.setColumnWidth(0, 28 * 256);
            summary.setColumnWidth(1, 42 * 256);

            Sheet detail = workbook.createSheet("Daily Entries");
            Row headings = detail.createRow(0);
            String[] columns = {"Date", "Hours", "Status", "Activities", "Supervisor Feedback", "Reviewed"};
            for (int i = 0; i < columns.length; i++) {
                Cell cell = headings.createCell(i);
                cell.setCellValue(columns[i]);
                cell.setCellStyle(headerStyle);
            }
            int detailRow = 1;
            for (LogbookEntry entry : entries) {
                Row row = detail.createRow(detailRow++);
                row.createCell(0).setCellValue(entry.getEntryDate().format(DATE_FORMAT));
                row.createCell(1).setCellValue(entry.getHoursWorked().doubleValue());
                row.createCell(2).setCellValue(entry.getStatus().name());
                row.createCell(3).setCellValue(safeText(entry.getActivities()));
                row.createCell(4).setCellValue(safeText(entry.getSupervisorFeedback()));
                row.createCell(5).setCellValue(entry.getReviewedAt() == null ? "" : entry.getReviewedAt().atZoneSameInstant(SOUTH_AFRICA).format(REVIEW_FORMAT));
            }
            detail.createFreezePane(0, 1);
            detail.setAutoFilter(new org.apache.poi.ss.util.CellRangeAddress(0, Math.max(0, detailRow - 1), 0, columns.length - 1));
            detail.setColumnWidth(0, 18 * 256);
            detail.setColumnWidth(1, 12 * 256);
            detail.setColumnWidth(2, 18 * 256);
            detail.setColumnWidth(3, 60 * 256);
            detail.setColumnWidth(4, 60 * 256);
            detail.setColumnWidth(5, 28 * 256);

            workbook.write(output);
            return output.toByteArray();
        }
    }

    private int addExcelRow(Sheet sheet, int rowIndex, CellStyle firstStyle, String first, String second) {
        Row row = sheet.createRow(rowIndex);
        Cell firstCell = row.createCell(0);
        firstCell.setCellValue(first);
        if (firstStyle != null) firstCell.setCellStyle(firstStyle);
        Cell secondCell = row.createCell(1);
        secondCell.setCellValue(second);
        if (firstStyle != null) secondCell.setCellStyle(firstStyle);
        return rowIndex + 1;
    }

    private byte[] renderCsv(
            YearMonth month, Internship internship, User intern,
            User supervisor, Organisation organisation, List<LogbookEntry> entries,
            BigDecimal approved, BigDecimal pending, BigDecimal draft, BigDecimal rejected
    ) {
        StringBuilder csv = new StringBuilder("\uFEFF");
        csv.append("WORKTRAIL MONTHLY INTERNSHIP REPORT,").append(csvCell(month.format(MONTH_FORMAT))).append("\r\n");
        csv.append("Organisation,").append(csvCell(organisation.getName())).append("\r\n");
        csv.append("Intern,").append(csvCell(intern.getFullName())).append("\r\n");
        csv.append("Supervisor,").append(csvCell(supervisor.getFullName())).append("\r\n");
        csv.append("Internship,").append(csvCell(internship.getTitle())).append("\r\n");
        csv.append("Start date,").append(csvCell(internship.getStartDate().format(DATE_FORMAT))).append("\r\n");
        csv.append("End date,").append(csvCell(internship.getEndDate() == null ? "Not specified" : internship.getEndDate().format(DATE_FORMAT))).append("\r\n\r\n");
        csv.append("Hours summary,Hours\r\n");
        csv.append("Approved hours,").append(approved.toPlainString()).append("\r\n");
        csv.append("Pending hours,").append(pending.toPlainString()).append("\r\n");
        csv.append("Draft hours,").append(draft.toPlainString()).append("\r\n");
        csv.append("Rejected hours,").append(rejected.toPlainString()).append("\r\n");
        csv.append("Total recorded hours,").append(approved.add(pending).add(draft).add(rejected).toPlainString()).append("\r\n");
        csv.append("Number of entries,").append(entries.size()).append("\r\n\r\n");
        csv.append("Date,Hours,Status,Activities,Supervisor Feedback,Reviewed\r\n");
        for (LogbookEntry entry : entries) {
            csv.append(csvCell(entry.getEntryDate().format(DATE_FORMAT))).append(',')
                    .append(entry.getHoursWorked().toPlainString()).append(',')
                    .append(csvCell(entry.getStatus().name())).append(',')
                    .append(csvCell(entry.getActivities())).append(',')
                    .append(csvCell(entry.getSupervisorFeedback())).append(',')
                    .append(csvCell(entry.getReviewedAt() == null ? "" : entry.getReviewedAt().atZoneSameInstant(SOUTH_AFRICA).format(REVIEW_FORMAT)))
                    .append("\r\n");
        }
        return csv.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8);
    }

    private String csvCell(String value) {
        String safe = safeText(value);
        if (!safe.isEmpty() && "=+-@\t\r".indexOf(safe.charAt(0)) >= 0) {
            safe = "'" + safe;
        }
        safe = safe.replace("\"", "\"\"");
        return "\"" + safe + "\"";
    }

    private String safeText(String value) {
        return value == null ? "" : value;
    }

    private User currentUser() {
        Authentication authentication = SecurityContextHolder
                .getContext()
                .getAuthentication();

        if (authentication == null
                || !authentication.isAuthenticated()) {
            throw new AccessDeniedException("Authentication required");
        }

        return userRepository
                .findByEmailIgnoreCase(authentication.getName())
                .filter(User::isEnabled)
                .orElseThrow(() -> new AccessDeniedException(
                        "Active user not found"
                ));
    }

    private static class PdfWriter {

        private static final float MARGIN = 46;
        private static final float BODY_SIZE = 9.5f;
        private static final float LINE_HEIGHT = 15;
        private static final float FOOTER_SPACE = 58;

        private final PDDocument document;
        private PDPage page;
        private PDPageContentStream stream;
        private float y;

        private PdfWriter(PDDocument document) throws IOException {
            this.document = document;
            newPage();
        }

        private void newPage() throws IOException {
            if (stream != null) {
                stream.close();
            }

            page = new PDPage(PDRectangle.A4);
            document.addPage(page);

            stream = new PDPageContentStream(document, page);
            y = page.getMediaBox().getHeight() - MARGIN;

            // Repeated top border on every page.
            stream.setNonStrokingColor(TEAL);
            stream.addRect(
                    0,
                    page.getMediaBox().getHeight() - 9,
                    page.getMediaBox().getWidth(),
                    9
            );
            stream.fill();
        }

        private float contentWidth() {
            return page.getMediaBox().getWidth() - 2 * MARGIN;
        }

        private void ensureSpace(float required) throws IOException {
            if (y - required < MARGIN + FOOTER_SPACE) {
                newPage();
            }
        }

        private void reportHeader(String reportingPeriod)
                throws IOException {

            ensureSpace(95);

            text("WORKTRAIL", BOLD, 22, NAVY, MARGIN, y);
            y -= 26;

            text(
                    "MONTHLY INTERNSHIP LOGBOOK REPORT",
                    BOLD, 11, TEAL, MARGIN, y
            );
            y -= 22;

            text(
                    "Reporting period: " + reportingPeriod,
                    REGULAR, 10, MUTED, MARGIN, y
            );
            y -= 15;

            rule(BORDER);
            y -= 13;
        }

        private void section(String heading) throws IOException {
            ensureSpace(52);
            y -= 14;

            stream.setNonStrokingColor(PALE);
            stream.addRect(
                    MARGIN, y - 23, contentWidth(), 32
            );
            stream.fill();

            text(
                    heading, BOLD, 10, NAVY,
                    MARGIN + 10, y - 11
            );
            y -= 43;
        }

        private void detail(String label, String value)
                throws IOException {

            ensureSpace(20);

            float labelWidth = 115;
            float valueWidth = contentWidth() - labelWidth;

            List<String> lines = wrap(
                    sanitize(value), REGULAR, BODY_SIZE, valueWidth
            );

            float height = Math.max(20, lines.size() * LINE_HEIGHT);

            ensureSpace(height);

            text(
                    label + ":", BOLD, BODY_SIZE,
                    MUTED, MARGIN, y
            );

            for (int i = 0; i < lines.size(); i++) {
                text(
                        lines.get(i), REGULAR, BODY_SIZE,
                        DARK, MARGIN + labelWidth,
                        y - i * LINE_HEIGHT
                );
            }

            y -= height;
        }

        private void summary(String label, String value)
                throws IOException {

            ensureSpace(24);

            text(
                    label, REGULAR, BODY_SIZE,
                    DARK, MARGIN + 6, y
            );

            float valueWidth = width(value, BOLD, BODY_SIZE);
            float x = MARGIN + contentWidth() - valueWidth - 6;

            text(
                    value, BOLD, BODY_SIZE,
                    NAVY, x, y
            );

            y -= 17;
            rule(BORDER);
            y -= 7;
        }

        private void entryHeader(
                String date,
                String hours,
                String status
        ) throws IOException {

            ensureSpace(54);
            y -= 13;

            stream.setNonStrokingColor(PALE);
            stream.addRect(
                    MARGIN, y - 22, contentWidth(), 31
            );
            stream.fill();

            String header = date + "  |  " + hours + "  |  " + status;

            writeWrapped(
                    header, BOLD, 9.5f, NAVY,
                    MARGIN + 9, contentWidth() - 18,
                    LINE_HEIGHT
            );

            y -= 12;
        }

        private void paragraph(String value) throws IOException {
            writeWrapped(
                    value, REGULAR, BODY_SIZE,
                    DARK, MARGIN + 6,
                    contentWidth() - 12, LINE_HEIGHT
            );
            y -= 5;
        }

        private void rule(Color color) throws IOException {
            stream.setStrokingColor(color);
            stream.setLineWidth(0.7f);
            stream.moveTo(MARGIN, y);
            stream.lineTo(MARGIN + contentWidth(), y);
            stream.stroke();
        }

        private void writeWrapped(
                String value,
                PDType1Font font,
                float fontSize,
                Color color,
                float x,
                float maxWidth,
                float lineHeight
        ) throws IOException {

            String safe = sanitize(value);

            for (String paragraph : safe.split("\\R", -1)) {
                List<String> lines = wrap(
                        paragraph, font, fontSize, maxWidth
                );

                for (String line : lines) {
                    ensureSpace(lineHeight);
                    text(line, font, fontSize, color, x, y);
                    y -= lineHeight;
                }
            }
        }

        private void text(
                String value,
                PDType1Font font,
                float fontSize,
                Color color,
                float x,
                float baseline
        ) throws IOException {

            stream.beginText();
            stream.setNonStrokingColor(color);
            stream.setFont(font, fontSize);
            stream.newLineAtOffset(x, baseline);
            stream.showText(sanitize(value));
            stream.endText();
        }

        private List<String> wrap(
                String value,
                PDType1Font font,
                float fontSize,
                float maxWidth
        ) throws IOException {

            List<String> result = new ArrayList<>();

            if (value.isBlank()) {
                result.add("");
                return result;
            }

            StringBuilder current = new StringBuilder();

            for (String word : value.split("\\s+")) {
                String candidate = current.isEmpty()
                        ? word : current + " " + word;

                if (width(candidate, font, fontSize) <= maxWidth) {
                    current = new StringBuilder(candidate);
                    continue;
                }

                if (!current.isEmpty()) {
                    result.add(current.toString());
                    current.setLength(0);
                }

                if (width(word, font, fontSize) <= maxWidth) {
                    current.append(word);
                    continue;
                }

                StringBuilder fragment = new StringBuilder();

                for (int offset = 0; offset < word.length(); offset++) {
                    String next = fragment.toString() + word.charAt(offset);

                    if (!fragment.isEmpty()
                            && width(next, font, fontSize) > maxWidth) {
                        result.add(fragment.toString());
                        fragment.setLength(0);
                    }

                    fragment.append(word.charAt(offset));
                }

                current.append(fragment);
            }

            if (!current.isEmpty()) {
                result.add(current.toString());
            }

            return result;
        }

        private float width(
                String value,
                PDType1Font font,
                float fontSize
        ) throws IOException {
            return font.getStringWidth(value) / 1000f * fontSize;
        }

        private String sanitize(String value) {
            if (value == null) {
                return "";
            }

            StringBuilder result = new StringBuilder();

            for (int i = 0; i < value.length();) {
                int cp = value.codePointAt(i);
                i += Character.charCount(cp);

                if (cp == '\n' || cp == '\r') {
                    result.append('\n');
                } else if (cp == '\t') {
                    result.append(' ');
                } else if ((cp >= 32 && cp <= 126)
                        || (cp >= 160 && cp <= 255)) {
                    result.append((char) cp);
                } else {
                    result.append('?');
                }
            }

            return result.toString();
        }

        private void finish() throws IOException {
            if (stream != null) {
                stream.close();
                stream = null;
            }

            int totalPages = document.getNumberOfPages();

            for (int index = 0; index < totalPages; index++) {
                PDPage target = document.getPage(index);

                try (PDPageContentStream footer =
                             new PDPageContentStream(
                                     document,
                                     target,
                                     PDPageContentStream.AppendMode.APPEND,
                                     true,
                                     true
                             )) {

                    float footerY = 36;
                    float width = target.getMediaBox().getWidth();

                    footer.setStrokingColor(BORDER);
                    footer.setLineWidth(0.7f);
                    footer.moveTo(MARGIN, footerY + 15);
                    footer.lineTo(width - MARGIN, footerY + 15);
                    footer.stroke();

                    footer.setNonStrokingColor(MUTED);
                    footer.beginText();
                    footer.setFont(REGULAR, 8);
                    footer.newLineAtOffset(MARGIN, footerY);
                    footer.showText(
                            "WorkTrail | Internship Logbook Report"
                    );
                    footer.endText();

                    String pageLabel = "Page " + (index + 1)
                            + " of " + totalPages;

                    float labelWidth =
                            REGULAR.getStringWidth(pageLabel)
                                    / 1000f * 8;

                    footer.beginText();
                    footer.setFont(REGULAR, 8);
                    footer.newLineAtOffset(
                            width - MARGIN - labelWidth,
                            footerY
                    );
                    footer.showText(pageLabel);
                    footer.endText();
                }
            }
        }
    }
}
