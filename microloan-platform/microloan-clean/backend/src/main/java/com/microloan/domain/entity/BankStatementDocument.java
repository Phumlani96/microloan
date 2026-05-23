package com.microloan.domain.entity;
import com.microloan.domain.enums.DocumentStatus;
import jakarta.persistence.*;
import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Entity @Table(name = "bank_statement_documents")
@EntityListeners(AuditingEntityListener.class)
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class BankStatementDocument {
    @Id @GeneratedValue(strategy = GenerationType.UUID) private UUID id;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "user_id", nullable = false) private User user;
    @Column(nullable = false) private String originalFileName;
    @Column(nullable = false) private String storedFilePath;
    @Column(nullable = false) private String fileType;
    private Long fileSizeBytes;
    @Column(nullable = false) private Integer periodMonth;
    @Column(nullable = false) private Integer periodYear;
    @Enumerated(EnumType.STRING) @Column(nullable = false) private DocumentStatus processingStatus = DocumentStatus.PENDING;
    private String processingError;
    private Integer transactionsExtracted;
    @CreatedDate @Column(updatable = false) private LocalDateTime uploadedAt;
    private LocalDateTime processedAt;
    @OneToMany(mappedBy = "document", cascade = CascadeType.ALL, fetch = FetchType.LAZY) private List<BankTransaction> transactions;
}
