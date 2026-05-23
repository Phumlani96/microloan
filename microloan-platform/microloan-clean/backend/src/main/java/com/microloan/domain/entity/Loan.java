package com.microloan.domain.entity;
import com.microloan.domain.enums.LoanStatus;
import jakarta.persistence.*;
import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Entity @Table(name = "loans")
@EntityListeners(AuditingEntityListener.class)
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Loan {
    @Id @GeneratedValue(strategy = GenerationType.UUID) private UUID id;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "user_id", nullable = false) private User user;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "reviewed_by") private User reviewedBy;
    @Column(nullable = false, precision = 15, scale = 2) private BigDecimal requestedAmount;
    @Column(precision = 15, scale = 2) private BigDecimal approvedAmount;
    @Column(precision = 7, scale = 4) private BigDecimal interestRate;
    private Integer termMonths;
    @Column(precision = 15, scale = 2) private BigDecimal monthlyInstallment;
    @Column(precision = 15, scale = 2) private BigDecimal outstandingBalance;
    @Column(precision = 15, scale = 2) private BigDecimal totalRepayable;
    @Enumerated(EnumType.STRING) @Column(nullable = false) private LoanStatus status = LoanStatus.PENDING;
    @Column(length = 500) private String purpose;
    @Column(length = 1000) private String rejectionReason;
    private String adminNotes;
    @CreatedDate @Column(updatable = false) private LocalDateTime appliedAt;
    private LocalDateTime approvedAt;
    private LocalDateTime disbursedAt;
    private LocalDateTime completedAt;
    @OneToMany(mappedBy = "loan", cascade = CascadeType.ALL, fetch = FetchType.LAZY) private List<Repayment> repayments;
}
