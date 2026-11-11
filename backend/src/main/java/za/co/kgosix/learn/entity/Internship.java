
package za.co.kgosix.learn.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.Generated;
import za.co.kgosix.learn.enums.InternshipStatus;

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

    public Internship(
            Long organisationId,
            Long internId,
            Long supervisorId,
            String title,
            LocalDate startDate,
            LocalDate endDate
    ) {
        this.organisationId = organisationId;
        this.internId = internId;
        this.supervisorId = supervisorId;
        this.title = title;
        this.startDate = startDate;
        this.endDate = endDate;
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

    public InternshipStatus getStatus() {
        return status;
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }

    public void setStatus(InternshipStatus status) {
        this.status = status;
    }
}
