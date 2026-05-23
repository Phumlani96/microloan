package com.microloan.domain.repository;
import com.microloan.domain.entity.Loan;
import com.microloan.domain.enums.LoanStatus;
import org.springframework.data.jpa.repository.*;
import org.springframework.stereotype.Repository;
import java.math.BigDecimal;
import java.util.*;
@Repository
public interface LoanRepository extends JpaRepository<Loan, UUID> {
    List<Loan> findByUserId(UUID userId);
    List<Loan> findByStatus(LoanStatus status);
    List<Loan> findByUserIdAndStatus(UUID userId, LoanStatus status);
    long countByStatus(LoanStatus status);
    @Query("SELECT SUM(l.outstandingBalance) FROM Loan l WHERE l.status = 'ACTIVE'")
    BigDecimal sumActiveOutstandingBalance();
    @Query("SELECT SUM(l.approvedAmount) FROM Loan l WHERE l.status IN ('ACTIVE','COMPLETED')")
    BigDecimal sumTotalDisbursed();
}
