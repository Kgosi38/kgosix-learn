
package za.co.kgosix.learn.repository;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import za.co.kgosix.learn.entity.Internship;

import java.util.List;
import java.util.Optional;

public interface InternshipRepository
        extends JpaRepository<Internship, Long> {

    // =========================================================
    // FIND INTERNSHIPS BY ORGANISATION
    // =========================================================

    List<Internship> findByOrganisationId(
            Long organisationId
    );

    // =========================================================
    // FIND INTERNSHIPS BY INTERN
    // =========================================================

    List<Internship> findByInternId(
            Long internId
    );

    // =========================================================
    // FIND INTERNSHIPS BY SUPERVISOR
    // =========================================================

    List<Internship> findBySupervisorId(
            Long supervisorId
    );

    // =========================================================
    // LOCK INTERNSHIP FOR LIFECYCLE OPERATIONS
    // =========================================================

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT i
            FROM Internship i
            WHERE i.id = :internshipId
            """)
    Optional<Internship> findByIdForUpdate(
            @Param("internshipId") Long internshipId
    );
}
