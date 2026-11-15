
package za.co.kgosix.learn.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import za.co.kgosix.learn.entity.User;
import za.co.kgosix.learn.enums.UserRole;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByRole(UserRole role);

    List<User> findByOrganisationId(Long organisationId);

    Optional<User> findByIdAndOrganisationId(
            Long id,
            Long organisationId
    );

    boolean existsByEmailIgnoreCaseAndIdNot(
            String email,
            Long id
    );
}
