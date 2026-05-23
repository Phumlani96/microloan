package com.microloan.domain.entity;
import com.microloan.domain.enums.TransactionType;
import jakarta.persistence.*;
import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity @Table(name = "ledger_transactions")
@EntityListeners(AuditingEntityListener.class)
@Getter @NoArgsConstructor @AllArgsConstructor @Builder
public class LedgerTransaction {
    @Id @GeneratedValue(strategy = GenerationType.UUID) private UUID id;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "wallet_id", nullable = false) private WalletAccount wallet;
    @Enumerated(EnumType.STRING) @Column(nullable = false) private TransactionType type;
    @Column(nullable = false, precision = 15, scale = 2) private BigDecimal amount;
    @Column(nullable = false, precision = 15, scale = 2) private BigDecimal balanceBefore;
    @Column(nullable = false, precision = 15, scale = 2) private BigDecimal balanceAfter;
    private UUID referenceId;
    private String referenceType;
    @Column(length = 500) private String description;
    private UUID createdBy;
    @CreatedDate @Column(updatable = false, nullable = false) private LocalDateTime createdAt;
}
