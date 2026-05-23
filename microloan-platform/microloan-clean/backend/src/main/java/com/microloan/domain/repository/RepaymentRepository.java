package com.microloan.domain.repository;
import com.microloan.domain.entity.Repayment;
import com.microloan.domain.enums.RepaymentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.time.LocalDate;
import java.util.*;
@Repository
public interface RepaymentRepository extends JpaRepository<Repayment, UUID> {
    List<Repayment> findByLoanId(UUID loanId);
    List<Repayment> findByDueDateAndStatus(LocalDate date, RepaymentStatus status);
    List<Repayment> findByDueDateBeforeAndStatus(LocalDate date, RepaymentStatus status);
    List<Repayment> findByLoanUserIdAndStatus(UUID userId, RepaymentStatus status);
    List<Repayment> findByLoanIdOrderByInstallmentNumber(UUID loanId);
    List<Repayment> findByStatusAndRetryCountLessThan(RepaymentStatus status, int maxRetries);
}
