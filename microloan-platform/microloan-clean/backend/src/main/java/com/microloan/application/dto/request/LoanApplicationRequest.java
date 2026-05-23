package com.microloan.application.dto.request;
import jakarta.validation.constraints.*;
import lombok.*;
import java.math.BigDecimal;
@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class LoanApplicationRequest {
    @NotNull @DecimalMin("500.00") public BigDecimal requestedAmount;
    @NotNull @Min(1) @Max(60) public Integer termMonths;
    @NotBlank public String purpose;
}
