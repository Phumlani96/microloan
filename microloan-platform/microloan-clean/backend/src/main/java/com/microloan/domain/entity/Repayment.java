package com.microloan.domain.entity;
import com.microloan.domain.enums.RepaymentStatus;
import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity @Table(name = "repayments")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Repayment {
    @Id @GeneratedValue(strategy = GenerationType.UUID) private UUID id;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "loan_id", nullable = false) private Loan loan;
    @Column(nullable = false) private Integer installmentNumber;
    @Column(nullable = false) private LocalDate dueDate;
    @Column(nullable = false, precision = 15, scale = 2) private BigDecimal principalComponent;
    @Column(nullable = false, precision = 15, scale = 2) private BigDecimal interestComponent;
    @Column(nullable = false, precision = 15, scale = 2) private BigDecimal totalAmount;
    @Column(precision = 15, scale = 2) private BigDecimal paidAmount = BigDecimal.ZERO;
    @Enumerated(EnumType.STRING) @Column(nullable = false) private RepaymentStatus status = RepaymentStatus.PENDING;
    private LocalDateTime paidAt;
    private Integer retryCount = 0;
    private String failureReason;
    private LocalDateTime lastRetryAt;
}
