package za.co.kgosix.learn.repository;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import za.co.kgosix.learn.entity.BusinessRegistration;
import za.co.kgosix.learn.enums.BusinessRegistrationStatus;

import java.util.List;
import java.util.Optional;

public interface BusinessRegistrationRepository
        extends JpaRepository<BusinessRegistration, Long> {

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByRegistrationNumber(String registrationNumber);

    Optional<BusinessRegistration> findByEmailIgnoreCase(String email);

    long countByStatus(BusinessRegistrationStatus status);

    List<BusinessRegistration> findAllByOrderByCreatedAtDesc();

    List<BusinessRegistration> findByStatusOrderByCreatedAtDesc(
            BusinessRegistrationStatus status
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT registration
            FROM BusinessRegistration registration
            WHERE registration.id = :id
            """)
    Optional<BusinessRegistration> findByIdForUpdate(
            @Param("id") Long id
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT registration
            FROM BusinessRegistration registration
            WHERE registration.verificationTokenHash = :tokenHash
            """)
    Optional<BusinessRegistration> findByVerificationTokenHashForUpdate(
            @Param("tokenHash") String tokenHash
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT registration
            FROM BusinessRegistration registration
            WHERE registration.activationTokenHash = :tokenHash
            """)
    Optional<BusinessRegistration> findByActivationTokenHashForUpdate(
            @Param("tokenHash") String tokenHash
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT registration
            FROM BusinessRegistration registration
            WHERE LOWER(registration.email) = LOWER(:email)
            """)
    Optional<BusinessRegistration> findByEmailForUpdate(
            @Param("email") String email
    );
}