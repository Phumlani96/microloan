package com.microloan.application.dto.request;
import jakarta.validation.constraints.*;
import lombok.*;
import java.math.BigDecimal;
@Data @NoArgsConstructor @AllArgsConstructor
public class AdminLoanDecisionRequest {
    @NotNull public BigDecimal approvedAmount;
    public BigDecimal interestRate;
    public String rejectionReason;
    public String adminNotes;
}
