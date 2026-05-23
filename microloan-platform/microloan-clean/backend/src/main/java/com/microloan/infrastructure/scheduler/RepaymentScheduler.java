package com.microloan.infrastructure.scheduler;
import com.microloan.application.service.*;
import com.microloan.domain.entity.*;
import com.microloan.domain.enums.RepaymentStatus;
import com.microloan.domain.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Component @RequiredArgsConstructor @Slf4j
public class RepaymentScheduler {
    private final RepaymentRepository repaymentRepository;
    private final LoanRepository loanRepository;
    private final WalletService walletService;
    private final LoanService loanService;
    private final NotificationService notificationService;

    @Value("${app.loan.retry-max-attempts:3}") private int maxRetries;

    @Scheduled(cron = "${app.scheduler.repayment-cron:0 0 8 * * *}")
    @Transactional
    public void processRepayments() {
        LocalDate today = LocalDate.now();
        log.info("=== Repayment scheduler running for {} ===", today);
        List<Repayment> due = repaymentRepository.findByDueDateAndStatus(today, RepaymentStatus.PENDING);
        log.info("Found {} repayments due today", due.size());
        due.forEach(this::processRepayment);
        List<Repayment> failed = repaymentRepository.findByStatusAndRetryCountLessThan(RepaymentStatus.FAILED, maxRetries);
        log.info("Retrying {} failed repayments", failed.size());
        failed.forEach(this::processRepayment);
        markOverdue();
    }

    @Scheduled(cron = "0 0 9 * * *")
    public void sendReminders() {
        LocalDate in3days = LocalDate.now().plusDays(3);
        List<Repayment> upcoming = repaymentRepository.findByDueDateAndStatus(in3days, RepaymentStatus.PENDING);
        upcoming.forEach(notificationService::sendRepaymentReminder);
        log.info("Sent {} repayment reminders", upcoming.size());
    }

    @Transactional
    protected void processRepayment(Repayment repayment) {
        Loan loan = repayment.getLoan();
        try {
            walletService.debit(loan.getUser().getId(), repayment.getTotalAmount(), repayment.getId(),
                "REPAYMENT", "Loan repayment #" + repayment.getInstallmentNumber() + " - " + loan.getId());
            repayment.setPaidAmount(repayment.getTotalAmount());
            repayment.setStatus(RepaymentStatus.PAID);
            repayment.setPaidAt(LocalDateTime.now());
            loan.setOutstandingBalance(loan.getOutstandingBalance().subtract(repayment.getPrincipalComponent()));
            if (loan.getOutstandingBalance().compareTo(BigDecimal.ZERO) <= 0) {
                loan.setStatus(com.microloan.domain.enums.LoanStatus.COMPLETED);
                loan.setCompletedAt(LocalDateTime.now());
                log.info("Loan {} fully repaid and COMPLETED", loan.getId());
            }
            loanRepository.save(loan);
            repaymentRepository.save(repayment);
            notificationService.sendRepaymentSuccess(repayment);
        } catch (WalletService.InsufficientFundsException e) {
            repayment.setRetryCount(repayment.getRetryCount() + 1);
            repayment.setLastRetryAt(LocalDateTime.now());
            repayment.setFailureReason(e.getMessage());
            if (repayment.getRetryCount() >= maxRetries) {
                repayment.setStatus(RepaymentStatus.FAILED);
                notificationService.sendRepaymentFailed(repayment);
                loanService.markOverdue(loan.getId());
                log.warn("Loan {} defaulted after {} failed attempts", loan.getId(), maxRetries);
            } else {
                log.warn("Repayment {} failed (attempt {}): {}", repayment.getId(), repayment.getRetryCount(), e.getMessage());
            }
            repaymentRepository.save(repayment);
        }
    }

    @Transactional
    protected void markOverdue() {
        List<Repayment> overdue = repaymentRepository.findByDueDateBeforeAndStatus(LocalDate.now().minusDays(1), RepaymentStatus.PENDING);
        overdue.forEach(r -> { r.setStatus(RepaymentStatus.OVERDUE); repaymentRepository.save(r); notificationService.sendOverdueWarning(r); });
        if (!overdue.isEmpty()) log.warn("Marked {} repayments as OVERDUE", overdue.size());
    }
}
