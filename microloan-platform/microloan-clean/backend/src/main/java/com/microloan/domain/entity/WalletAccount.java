package com.microloan.domain.entity;
import jakarta.persistence.*;
import lombok.*;
import org.springframework.data.annotation.*;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity @Table(name = "wallet_accounts")
@EntityListeners(AuditingEntityListener.class)
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class WalletAccount {
    @Id @GeneratedValue(strategy = GenerationType.UUID) private UUID id;
    @OneToOne(fetch = FetchType.LAZY) @JoinColumn(name = "user_id", unique = true, nullable = false) private User user;
    @Column(unique = true, nullable = false) private String accountNumber;
    @Column(nullable = false, precision = 15, scale = 2) private BigDecimal balance = BigDecimal.ZERO;
    @Column(nullable = false, length = 3) private String currency = "ZAR";
    private boolean active = true;
    @CreatedDate @Column(updatable = false) private LocalDateTime createdAt;
    @LastModifiedDate private LocalDateTime updatedAt;
    @Version private Long version;
}
