package com.microloan.domain.entity;
import com.microloan.domain.enums.TransactionCategory;
import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

@Entity @Table(name = "bank_transactions")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class BankTransaction {
    @Id @GeneratedValue(strategy = GenerationType.UUID) private UUID id;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "document_id", nullable = false) private BankStatementDocument document;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "user_id", nullable = false) private User user;
    @Column(nullable = false) private LocalDate transactionDate;
    @Column(nullable = false, length = 500) private String description;
    @Column(nullable = false, precision = 15, scale = 2) private BigDecimal amount;
    @Column(precision = 15, scale = 2) private BigDecimal runningBalance;
    @Column(nullable = false) private String direction;
    @Enumerated(EnumType.STRING) @Column(nullable = false) private TransactionCategory category = TransactionCategory.OTHER;
    private boolean isSalary = false;
    private boolean isRecurring = false;
    private boolean isOverdraft = false;
    private String merchantName;
}
