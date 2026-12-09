package za.co.kgosix.learn.dto;
import java.math.BigDecimal; import java.time.*; import za.co.kgosix.learn.entity.StipendPayment;
public record StipendPaymentResponse(Long id,Long stipendAgreementId,LocalDate periodStart,BigDecimal amountPaid,LocalDate paidAt,String paymentReference,String notes,Long recordedBy,OffsetDateTime createdAt){public static StipendPaymentResponse from(StipendPayment p){return new StipendPaymentResponse(p.getId(),p.getStipendAgreementId(),p.getPeriodStart(),p.getAmountPaid(),p.getPaidAt(),p.getPaymentReference(),p.getNotes(),p.getRecordedBy(),p.getCreatedAt());}}
