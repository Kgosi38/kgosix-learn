package za.co.kgosix.learn.service;

import java.nio.charset.StandardCharsets;
import java.time.YearMonth;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import za.co.kgosix.learn.entity.*;
import za.co.kgosix.learn.enums.UserRole;
import za.co.kgosix.learn.repository.*;

@Service
public class StipendPaymentExportService {
    private final UserRepository users;
    private final StipendAgreementRepository agreements;
    private final StipendPaymentRepository payments;
    private final InternshipRepository internships;

    public StipendPaymentExportService(UserRepository users, StipendAgreementRepository agreements, StipendPaymentRepository payments, InternshipRepository internships) {
        this.users = users; this.agreements = agreements; this.payments = payments; this.internships = internships;
    }

    @Transactional(readOnly = true)
    public byte[] exportMonth(String monthText) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) throw new AccessDeniedException("Authentication required");
        User actor = users.findByEmailIgnoreCase(authentication.getName()).orElseThrow(() -> new AccessDeniedException("User not found"));
        if (actor.getRole() != UserRole.ADMIN || actor.getOrganisationId() == null) throw new AccessDeniedException("Organisation administrator access required");
        final YearMonth month;
        try { month = YearMonth.parse(monthText); }
        catch (RuntimeException ex) { throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Month must use YYYY-MM format"); }
        List<StipendPayment> rows = payments.findForOrganisationAndPeriod(actor.getOrganisationId(), month.atDay(1), month.atEndOfMonth());
        StringBuilder csv = new StringBuilder("Payment period,Intern,Internship,Agreed monthly stipend (ZAR),Amount paid (ZAR),Paid date,Payment reference\r\n");
        for (StipendPayment payment : rows) {
            StipendAgreement agreement = agreements.findById(payment.getStipendAgreementId()).orElse(null);
            if (agreement == null || !agreement.getOrganisationId().equals(actor.getOrganisationId())) continue;
            User intern = users.findById(agreement.getInternId()).orElse(null);
            Internship internship = internships.findById(agreement.getInternshipId()).orElse(null);
            csv.append(cell(payment.getPeriodStart().toString())).append(',')
               .append(cell(intern == null ? "Unknown" : intern.getFullName())).append(',')
               .append(cell(internship == null ? "Unknown" : internship.getTitle())).append(',')
               .append(agreement.getMonthlyAmount().toPlainString()).append(',')
               .append(payment.getAmountPaid().toPlainString()).append(',')
               .append(cell(payment.getPaidAt().toString())).append(',')
               .append(cell(payment.getPaymentReference() == null ? "" : payment.getPaymentReference())).append("\r\n");
        }
        return csv.toString().getBytes(StandardCharsets.UTF_8);
    }

    private String cell(String value) {
        String safe = value == null ? "" : value;
        if (!safe.isEmpty() && "=+-@".indexOf(safe.charAt(0)) >= 0) safe = "'" + safe;
        return "\"" + safe.replace("\"", "\"\"") + "\"";
    }
}
