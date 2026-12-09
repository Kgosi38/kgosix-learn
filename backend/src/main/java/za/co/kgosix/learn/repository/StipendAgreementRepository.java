package za.co.kgosix.learn.repository;
import java.util.List; import java.util.Optional; import org.springframework.data.jpa.repository.JpaRepository; import za.co.kgosix.learn.entity.StipendAgreement;
public interface StipendAgreementRepository extends JpaRepository<StipendAgreement,Long>{List<StipendAgreement> findByOrganisationIdOrderByEffectiveFromDesc(Long organisationId); List<StipendAgreement> findByInternIdOrderByEffectiveFromDesc(Long internId); Optional<StipendAgreement> findByIdAndOrganisationId(Long id,Long organisationId);}
