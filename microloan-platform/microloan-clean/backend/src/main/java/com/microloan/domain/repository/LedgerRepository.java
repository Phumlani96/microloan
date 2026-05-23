package com.microloan.domain.repository;
import com.microloan.domain.entity.LedgerTransaction;
import com.microloan.domain.enums.TransactionType;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.*;
@Repository
public interface LedgerRepository extends JpaRepository<LedgerTransaction, UUID> {
    Page<LedgerTransaction> findByWalletIdOrderByCreatedAtDesc(UUID walletId, Pageable pageable);
    List<LedgerTransaction> findByWalletIdAndType(UUID walletId, TransactionType type);
    List<LedgerTransaction> findByReferenceId(UUID referenceId);
}
