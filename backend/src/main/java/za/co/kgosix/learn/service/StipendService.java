package za.co.kgosix.learn.service;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import za.co.kgosix.learn.dto.CreateStipendAgreementRequest;
import za.co.kgosix.learn.dto.RecordStipendPaymentRequest;
import za.co.kgosix.learn.dto.StipendAgreementResponse;
import za.co.kgosix.learn.dto.StipendPaymentResponse;
import za.co.kgosix.learn.entity.Internship;
import za.co.kgosix.learn.entity.StipendAgreement;
import za.co.kgosix.learn.entity.StipendPayment;
import za.co.kgosix.learn.entity.User;
import za.co.kgosix.learn.enums.UserRole;
import za.co.kgosix.learn.repository.InternshipRepository;
import za.co.kgosix.learn.repository.StipendAgreementRepository;
import za.co.kgosix.learn.repository.StipendPaymentRepository;
import za.co.kgosix.learn.repository.UserRepository;

@Service
public class StipendService {

    private final UserRepository users;
    private final InternshipRepository internships;
    private final StipendAgreementRepository agreements;
    private final StipendPaymentRepository payments;

    public StipendService(
            UserRepository users,
            InternshipRepository internships,
            StipendAgreementRepository agreements,
            StipendPaymentRepository payments
    ) {
        this.users = users;
        this.internships = internships;
        this.agreements = agreements;
        this.payments = payments;
    }

    @Transactional
    public StipendAgreementResponse create(
            CreateStipendAgreementRequest request
    ) {
        User actor = currentUser();
        requireOrganisationAdmin(actor);

        Internship internship = internships.findByIdForUpdate(
                request.internshipId()
        ).orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Internship not found"
        ));

        if (!Objects.equals(
                internship.getOrganisationId(),
                actor.getOrganisationId()
        )) {
            throw new AccessDeniedException(
                    "Internship belongs to another organisation"
            );
        }

        if (request.effectiveTo() != null
                && request.effectiveTo().isBefore(request.effectiveFrom())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "End date cannot be before start date"
            );
        }

        LocalDate requestedEnd = request.effectiveTo() == null
                ? LocalDate.MAX
                : request.effectiveTo();

        boolean overlaps = agreements
                .findByOrganisationIdOrderByEffectiveFromDesc(
                        actor.getOrganisationId()
                )
                .stream()
                .filter(existing -> Objects.equals(
                        existing.getInternshipId(),
                        internship.getId()
                ))
                .anyMatch(existing -> {
                    LocalDate existingEnd = existing.getEffectiveTo() == null
                            ? LocalDate.MAX
                            : existing.getEffectiveTo();

                    return !request.effectiveFrom().isAfter(existingEnd)
                            && !existing.getEffectiveFrom().isAfter(requestedEnd);
                });

        if (overlaps) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "A stipend agreement already covers part of these dates"
            );
        }

        StipendAgreement saved = agreements.save(
                new StipendAgreement(
                        internship.getId(),
                        internship.getOrganisationId(),
                        internship.getInternId(),
                        request.monthlyAmount(),
                        request.effectiveFrom(),
                        request.effectiveTo(),
                        request.expectedPaymentDay(),
                        request.notes(),
                        actor.getId()
                )
        );

        return StipendAgreementResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public List<StipendAgreementResponse> listForInternship(
            Long internshipId
    ) {
        User actor = currentUser();

        Internship internship = internships.findById(internshipId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Internship not found"
                ));

        boolean allowed = switch (actor.getRole()) {
            case PLATFORM_ADMIN -> true;
            case ADMIN, HR -> Objects.equals(
                    internship.getOrganisationId(),
                    actor.getOrganisationId()
            );
            case SUPERVISOR -> false;
            case INTERN -> Objects.equals(
                    internship.getInternId(), actor.getId()
            ) && Objects.equals(
                    internship.getOrganisationId(), actor.getOrganisationId()
            );
        };

        if (!allowed) {
            throw new AccessDeniedException(
                    "You cannot view stipend information for this internship"
            );
        }

        if (actor.getRole() == UserRole.INTERN) {
            return agreements.findByInternIdOrderByEffectiveFromDesc(
                            actor.getId()
                    )
                    .stream()
                    .filter(a -> Objects.equals(
                            a.getInternshipId(), internshipId
                    ))
                    .map(StipendAgreementResponse::from)
                    .toList();
        }

        return agreements.findByOrganisationIdOrderByEffectiveFromDesc(
                        internship.getOrganisationId()
                )
                .stream()
                .filter(a -> Objects.equals(
                        a.getInternshipId(), internshipId
                ))
                .map(StipendAgreementResponse::from)
                .toList();
    }

    @Transactional
    public StipendPaymentResponse recordPayment(
            Long agreementId,
            RecordStipendPaymentRequest request
    ) {
        User actor = currentUser();
        requireOrganisationAdmin(actor);

        StipendAgreement agreement = agreements
                .findByIdAndOrganisationId(
                        agreementId,
                        actor.getOrganisationId()
                )
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Stipend agreement not found"
                ));

        LocalDate today = LocalDate.now();

        if (request.periodStart().getDayOfMonth() != 1) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Payment period must use the first day of its month"
            );
        }

        if (request.paidAt().isBefore(request.periodStart())
                || request.paidAt().isAfter(today)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Payment date must be on or after the payment period and cannot be in the future"
            );
        }

        if (request.periodStart().isAfter(today.withDayOfMonth(1))) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "A future payment period cannot be marked as paid"
            );
        }

        if (request.amountPaid().compareTo(agreement.getMonthlyAmount()) > 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Recorded payment cannot exceed the monthly stipend amount"
            );
        }

        if (request.periodStart().isBefore(agreement.getEffectiveFrom())
                || (agreement.getEffectiveTo() != null
                && request.periodStart().isAfter(agreement.getEffectiveTo()))) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Payment period must fall within the stipend agreement dates"
            );
        }

        try {
            StipendPayment saved = payments.saveAndFlush(
                    new StipendPayment(
                            agreementId,
                            request.periodStart(),
                            request.amountPaid(),
                            request.paidAt(),
                            request.paymentReference(),
                            request.notes(),
                            actor.getId()
                    )
            );
            return StipendPaymentResponse.from(saved);
        } catch (DataIntegrityViolationException exception) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "A payment has already been recorded for this agreement and period"
            );
        }
    }

    @Transactional(readOnly = true)
    public List<StipendPaymentResponse> payments(Long agreementId) {
        User actor = currentUser();

        StipendAgreement agreement = agreements.findById(agreementId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Stipend agreement not found"
                ));

        boolean allowed = actor.getRole() == UserRole.PLATFORM_ADMIN
                || (Objects.equals(
                        agreement.getOrganisationId(),
                        actor.getOrganisationId()
                ) && (actor.getRole() == UserRole.ADMIN
                || actor.getRole() == UserRole.HR))
                || (actor.getRole() == UserRole.INTERN
                && Objects.equals(agreement.getInternId(), actor.getId()));

        if (!allowed) {
            throw new AccessDeniedException(
                    "You cannot view these payment records"
            );
        }

        return payments.findByStipendAgreementIdOrderByPeriodStartDesc(
                        agreementId
                )
                .stream()
                .map(StipendPaymentResponse::from)
                .toList();
    }

    private User currentUser() {
        Authentication authentication = SecurityContextHolder
                .getContext()
                .getAuthentication();

        if (authentication == null || !authentication.isAuthenticated()) {
            throw new AccessDeniedException("Authentication required");
        }

        return users.findByEmailIgnoreCase(authentication.getName())
                .orElseThrow(() -> new AccessDeniedException("User not found"));
    }

    private void requireOrganisationAdmin(User user) {
        if (user.getRole() != UserRole.ADMIN
                || user.getOrganisationId() == null) {
            throw new AccessDeniedException(
                    "Only organisation administrators can manage stipend records"
            );
        }
    }
}
