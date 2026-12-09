
package za.co.kgosix.learn.repository;

import jakarta.persistence.LockModeType;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import za.co.kgosix.learn.dto.PlatformInternshipResponse;
import za.co.kgosix.learn.entity.Internship;
import za.co.kgosix.learn.enums.InternshipStatus;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface InternshipRepository
        extends JpaRepository<Internship, Long> {

    long countByStatus(InternshipStatus status);

    // =========================================================
    // FIND INTERNSHIP WITH PESSIMISTIC WRITE LOCK
    // =========================================================

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT i FROM Internship i WHERE i.id = :id")
    Optional<Internship> findByIdForUpdate(@Param("id") Long id);

    // =========================================================
    // PLATFORM ADMIN INTERNSHIP OVERSIGHT
    // =========================================================

    @Query(
            value = """
                    SELECT new za.co.kgosix.learn.dto.PlatformInternshipResponse(
                        i.id,
                        i.organisationId,
                        o.name,
                        i.internId,
                        intern.fullName,
                        i.supervisorId,
                        supervisor.fullName,
                        i.title,
                        i.startDate,
                        i.endDate,
                        i.requiredHours,
                        i.status,
                        i.createdAt
                    )
                    FROM Internship i
                    JOIN Organisation o ON o.id = i.organisationId
                    JOIN User intern ON intern.id = i.internId
                    JOIN User supervisor ON supervisor.id = i.supervisorId
                    WHERE (:status IS NULL OR i.status = :status)
                      AND (
                          LOWER(i.title) LIKE LOWER(CONCAT('%', :search, '%'))
                          OR LOWER(o.name) LIKE LOWER(CONCAT('%', :search, '%'))
                          OR LOWER(intern.fullName) LIKE LOWER(CONCAT('%', :search, '%'))
                          OR LOWER(supervisor.fullName) LIKE LOWER(CONCAT('%', :search, '%'))
                      )
                    """,
            countQuery = """
                    SELECT COUNT(i)
                    FROM Internship i
                    JOIN Organisation o ON o.id = i.organisationId
                    JOIN User intern ON intern.id = i.internId
                    JOIN User supervisor ON supervisor.id = i.supervisorId
                    WHERE (:status IS NULL OR i.status = :status)
                      AND (
                          LOWER(i.title) LIKE LOWER(CONCAT('%', :search, '%'))
                          OR LOWER(o.name) LIKE LOWER(CONCAT('%', :search, '%'))
                          OR LOWER(intern.fullName) LIKE LOWER(CONCAT('%', :search, '%'))
                          OR LOWER(supervisor.fullName) LIKE LOWER(CONCAT('%', :search, '%'))
                      )
                    """
    )
    Page<PlatformInternshipResponse> findPlatformInternships(
            @Param("status") InternshipStatus status,
            @Param("search") String search,
            Pageable pageable
    );

    // =========================================================
    // FIND INTERNSHIPS BY ORGANISATION
    // =========================================================

    List<Internship> findByOrganisationId(Long organisationId);

    // =========================================================
    // FIND INTERNSHIPS BY INTERN
    // =========================================================

    List<Internship> findByInternId(Long internId);

    // =========================================================
    // FIND INTERNSHIPS BY SUPERVISOR
    // =========================================================

    List<Internship> findBySupervisorId(Long supervisorId);

    // =========================================================
    // FIND ACTIVE INTERNSHIPS ELIGIBLE FOR REMINDERS
    // =========================================================

    @Query("""
            SELECT i
            FROM Internship i
            WHERE i.status = :status
              AND i.startDate <= :today
              AND (
                  i.endDate IS NULL
                  OR i.endDate >= :today
              )
            ORDER BY i.id ASC
            """)
    List<Internship> findActiveInternshipsForReminders(
            @Param("status") InternshipStatus status,
            @Param("today") LocalDate today
    );
}
