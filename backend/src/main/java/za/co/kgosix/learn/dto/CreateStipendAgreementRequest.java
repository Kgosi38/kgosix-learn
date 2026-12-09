package za.co.kgosix.learn.dto;
import jakarta.validation.constraints.*; import java.math.BigDecimal; import java.time.LocalDate;
public record CreateStipendAgreementRequest(@NotNull @Positive Long internshipId,@NotNull @DecimalMin("0.01") @Digits(integer=10,fraction=2) BigDecimal monthlyAmount,@NotNull LocalDate effectiveFrom,LocalDate effectiveTo,@Min(1) @Max(28) Integer expectedPaymentDay,@Size(max=2000) String notes){}
