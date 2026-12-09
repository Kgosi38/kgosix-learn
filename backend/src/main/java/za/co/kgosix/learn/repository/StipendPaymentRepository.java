package za.co.kgosix.learn.repository;
import java.util.List; import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param; import za.co.kgosix.learn.entity.StipendPayment;
public interface StipendPaymentRepository extends JpaRepository<StipendPayment,Long>{List<StipendPayment> findByStipendAgreementIdOrderByPeriodStartDesc(Long agreementId);
 @Query("SELECT p FROM StipendPayment p JOIN StipendAgreement a ON a.id = p.stipendAgreementId WHERE a.organisationId = :organisationId AND p.periodStart BETWEEN :fromDate AND :toDate ORDER BY p.periodStart ASC")
 List<StipendPayment> findForOrganisationAndPeriod(@Param("organisationId") Long organisationId, @Param("fromDate") java.time.LocalDate from, @Param("toDate") java.time.LocalDate to);}
