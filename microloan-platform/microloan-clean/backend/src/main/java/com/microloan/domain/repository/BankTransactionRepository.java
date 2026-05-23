package com.microloan.domain.repository;
import com.microloan.domain.entity.BankTransaction;
import com.microloan.domain.enums.TransactionCategory;
import org.springframework.data.jpa.repository.*;
import org.springframework.stereotype.Repository;
import java.time.LocalDate;
import java.util.*;
@Repository
public interface BankTransactionRepository extends JpaRepository<BankTransaction, UUID> {
    List<BankTransaction> findByUserIdOrderByTransactionDateDesc(UUID userId);
    List<BankTransaction> findByUserIdAndTransactionDateBetween(UUID userId, LocalDate from, LocalDate to);
    List<BankTransaction> findByUserIdAndCategory(UUID userId, TransactionCategory category);
    @Query("SELECT t FROM BankTransaction t WHERE t.user.id = :userId AND t.isSalary = true ORDER BY t.transactionDate DESC")
    List<BankTransaction> findSalaryTransactions(UUID userId);
    @Query("SELECT t FROM BankTransaction t WHERE t.user.id = :userId AND t.isOverdraft = true")
    List<BankTransaction> findOverdraftTransactions(UUID userId);
}
