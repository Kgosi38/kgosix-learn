package za.co.kgosix.learn.dto;
import jakarta.validation.constraints.*; import java.math.BigDecimal; import java.time.LocalDate;
public record RecordStipendPaymentRequest(@NotNull LocalDate periodStart,@NotNull @DecimalMin("0.01") @Digits(integer=10,fraction=2) BigDecimal amountPaid,@NotNull LocalDate paidAt,@Size(max=150) String paymentReference,@Size(max=2000) String notes){}
