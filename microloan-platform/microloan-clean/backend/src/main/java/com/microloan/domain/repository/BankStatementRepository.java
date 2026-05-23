package com.microloan.domain.repository;
import com.microloan.domain.entity.BankStatementDocument;
import com.microloan.domain.enums.DocumentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.*;
@Repository
public interface BankStatementRepository extends JpaRepository<BankStatementDocument, UUID> {
    List<BankStatementDocument> findByUserIdOrderByPeriodYearDescPeriodMonthDesc(UUID userId);
    List<BankStatementDocument> findByUserIdAndProcessingStatus(UUID userId, DocumentStatus status);
    boolean existsByUserIdAndPeriodYearAndPeriodMonth(UUID userId, int year, int month);
    long countByUserIdAndProcessingStatus(UUID userId, DocumentStatus status);
}
