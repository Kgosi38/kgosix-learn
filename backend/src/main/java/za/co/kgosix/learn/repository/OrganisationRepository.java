
package za.co.kgosix.learn.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import za.co.kgosix.learn.entity.Organisation;

public interface OrganisationRepository
        extends JpaRepository<Organisation, Long> {

}
