
package za.co.kgosix.learn.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.Generated;
import za.co.kgosix.learn.enums.InternshipStatus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;

@Entity
@Table(name = "internships")
public class Internship {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "organisation_id", nullable = false)
    private Long organisationId;

    @Column(name = "intern_id", nullable = false)
    private Long internId;

    @Column(name = "supervisor_id", nullable = false)
    private Long supervisorId;

    @Column(nullable = false, length = 150)
    private String title;

    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;

    @Column(name = "end_date")
    private LocalDate endDate;

    @Column(
            name = "required_hours",
            precision = 10,
            scale = 2
    )
    private BigDecimal requiredHours;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private InternshipStatus status = InternshipStatus.ACTIVE;

    @Generated
    @Column(
            name = "created_at",
            nullable = false,
            insertable = false,
            updatable = false
    )
    private OffsetDateTime createdAt;

    protected Internship() {
    }

    // Existing constructor: retained for compatibility.

    public Internship(
            Long organisationId,
            Long internId,
            Long supervisorId,
            String title,
            LocalDate startDate,
            LocalDate endDate
    ) {
        this(
                organisationId,
                internId,
                supervisorId,
                title,
                startDate,
                endDate,
                null
        );
    }

    // New constructor: supports required internship hours.

    public Internship(
            Long organisationId,
            Long internId,
            Long supervisorId,
            String title,
            LocalDate startDate,
            LocalDate endDate,
            BigDecimal requiredHours
    ) {
        this.organisationId = organisationId;
        this.internId = internId;
        this.supervisorId = supervisorId;
        this.title = title;
        this.startDate = startDate;
        this.endDate = endDate;
        setRequiredHours(requiredHours);
        this.status = InternshipStatus.ACTIVE;
    }

    public Long getId() {
        return id;
    }

    public Long getOrganisationId() {
        return organisationId;
    }

    public Long getInternId() {
        return internId;
    }

    public Long getSupervisorId() {
        return supervisorId;
    }

    public String getTitle() {
        return title;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public LocalDate getEndDate() {
        return endDate;
    }

    public BigDecimal getRequiredHours() {
        return requiredHours;
    }

    public InternshipStatus getStatus() {
        return status;
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }

    public void setRequiredHours(BigDecimal requiredHours) {

        if (requiredHours != null) {

            if (requiredHours.signum() <= 0) {
                throw new IllegalArgumentException(
                        "Required hours must be greater than zero"
                );
            }

            if (requiredHours.scale() > 2) {
                throw new IllegalArgumentException(
                        "Required hours cannot have more than two decimal places"
                );
            }

            if (requiredHours.precision() - requiredHours.scale() > 8) {
                throw new IllegalArgumentException(
                        "Required hours exceed the supported range"
                );
            }
        }

        this.requiredHours = requiredHours;
    }

    public void setStatus(InternshipStatus status) {
        this.status = status;
    }
}
