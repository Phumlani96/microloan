package com.microloan.domain.entity;
import jakarta.persistence.*;
import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity @Table(name = "affordability_profiles")
@EntityListeners(AuditingEntityListener.class)
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class AffordabilityProfile {
    @Id @GeneratedValue(strategy = GenerationType.UUID) private UUID id;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "user_id", nullable = false) private User user;
    @Column(precision = 15, scale = 2) private BigDecimal avgMonthlyIncome;
    @Column(precision = 15, scale = 2) private BigDecimal avgMonthlyExpenses;
    @Column(precision = 15, scale = 2) private BigDecimal disposableIncome;
    @Column(precision = 15, scale = 2) private BigDecimal maxRepaymentAmount;
    @Column(precision = 15, scale = 2) private BigDecimal maxLoanAmount;
    private Integer overdraftCount;
    private Integer monthsAnalyzed;
    private Integer incomeStabilityScore;
    private Boolean eligible;
    @Column(length = 1000) private String rejectionReason;
    @CreatedDate @Column(updatable = false) private LocalDateTime calculatedAt;
}
