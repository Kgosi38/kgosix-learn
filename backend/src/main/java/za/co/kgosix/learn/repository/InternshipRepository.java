
package za.co.kgosix.learn.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import za.co.kgosix.learn.entity.Internship;

import java.util.List;

public interface InternshipRepository
        extends JpaRepository<Internship, Long> {

    List<Internship> findByOrganisationId(Long organisationId);

    List<Internship> findByInternId(Long internId);

    List<Internship> findBySupervisorId(Long supervisorId);
}
