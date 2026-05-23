package com.microloan.domain.entity;
import com.microloan.domain.enums.RiskLevel;
import jakarta.persistence.*;
import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity @Table(name = "risk_scores")
@EntityListeners(AuditingEntityListener.class)
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class RiskScore {
    @Id @GeneratedValue(strategy = GenerationType.UUID) private UUID id;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "user_id", nullable = false) private User user;
    @Column(nullable = false) private Integer score;
    @Enumerated(EnumType.STRING) @Column(nullable = false) private RiskLevel riskLevel;
    private Integer incomeStability;
    private Integer overdraftPenalty;
    private Integer debtRatioScore;
    private Integer savingsBehavior;
    @Column(precision = 7, scale = 4) private BigDecimal debtRatio;
    @Column(length = 1000) private String scoreBreakdown;
    @CreatedDate @Column(updatable = false) private LocalDateTime generatedAt;
}
