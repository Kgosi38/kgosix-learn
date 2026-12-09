package za.co.kgosix.learn.entity;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.*;
@Entity @Table(name="stipend_agreements")
public class StipendAgreement {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @Column(name="internship_id",nullable=false) private Long internshipId; @Column(name="organisation_id",nullable=false) private Long organisationId; @Column(name="intern_id",nullable=false) private Long internId;
 @Column(name="monthly_amount",nullable=false,precision=12,scale=2) private BigDecimal monthlyAmount; @Column(nullable=false,length=3) private String currency="ZAR";
 @Column(name="effective_from",nullable=false) private LocalDate effectiveFrom; @Column(name="effective_to") private LocalDate effectiveTo; @Column(name="expected_payment_day",nullable=false) private Integer expectedPaymentDay=25; @Column(columnDefinition="TEXT") private String notes; @Column(name="created_by",nullable=false) private Long createdBy; @Column(name="created_at",nullable=false,updatable=false) private OffsetDateTime createdAt;
 protected StipendAgreement(){}
 public StipendAgreement(Long internshipId,Long organisationId,Long internId,BigDecimal amount,LocalDate from,LocalDate to,Integer day,String notes,Long creator){this.internshipId=internshipId;this.organisationId=organisationId;this.internId=internId;this.monthlyAmount=amount;this.effectiveFrom=from;this.effectiveTo=to;this.expectedPaymentDay=day==null?25:day;this.notes=notes;this.createdBy=creator;this.createdAt=OffsetDateTime.now();}
 public Long getId(){return id;} public Long getInternshipId(){return internshipId;} public Long getOrganisationId(){return organisationId;} public Long getInternId(){return internId;} public BigDecimal getMonthlyAmount(){return monthlyAmount;} public String getCurrency(){return currency;} public LocalDate getEffectiveFrom(){return effectiveFrom;} public LocalDate getEffectiveTo(){return effectiveTo;} public Integer getExpectedPaymentDay(){return expectedPaymentDay;} public String getNotes(){return notes;} public Long getCreatedBy(){return createdBy;} public OffsetDateTime getCreatedAt(){return createdAt;}
}
