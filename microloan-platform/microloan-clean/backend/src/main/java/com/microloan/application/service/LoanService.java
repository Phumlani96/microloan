package com.microloan.application.service;
import com.microloan.domain.entity.*;
import com.microloan.domain.enums.*;
import com.microloan.domain.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.*;
import java.util.*;

@Service @RequiredArgsConstructor @Slf4j
public class LoanService {
    private final LoanRepository loanRepository;
    private final RepaymentRepository repaymentRepository;
    private final AffordabilityRepository affordabilityRepository;
    private final UserRepository userRepository;
    private final WalletService walletService;
    private final NotificationService notificationService;

    @Value("${app.loan.default-interest-rate:0.18}") private BigDecimal defaultInterestRate;

    @Transactional
    public Loan apply(UUID userId, BigDecimal amount, Integer termMonths, String purpose) {
        User user = userRepository.findById(userId).orElseThrow(() -> new IllegalArgumentException("User not found"));
        AffordabilityProfile profile = affordabilityRepository.findTopByUserIdOrderByCalculatedAtDesc(userId)
            .orElseThrow(() -> new IllegalStateException("Upload and analyze bank statements before applying"));
        if (!profile.getEligible()) throw new IllegalStateException("Application rejected: " + profile.getRejectionReason());
        if (profile.getMaxLoanAmount() != null && amount.compareTo(profile.getMaxLoanAmount()) > 0)
            throw new IllegalArgumentException("Requested R" + amount + " exceeds eligible limit of R" + profile.getMaxLoanAmount());

        BigDecimal installment = calcInstallment(amount, defaultInterestRate, termMonths);
        Loan loan = Loan.builder().user(user).requestedAmount(amount)
            .interestRate(defaultInterestRate).termMonths(termMonths)
            .monthlyInstallment(installment).totalRepayable(installment.multiply(BigDecimal.valueOf(termMonths)))
            .status(LoanStatus.PENDING).purpose(purpose).build();
        loan = loanRepository.save(loan);
        log.info("Loan applied: {} for {} R{}", loan.getId(), userId, amount);
        return loan;
    }

    @Transactional
    public Loan approve(UUID loanId, UUID adminId, BigDecimal approvedAmount, BigDecimal interestRate, String notes) {
        Loan loan = findById(loanId);
        User admin = userRepository.findById(adminId).orElseThrow();
        if (loan.getStatus() != LoanStatus.PENDING) throw new IllegalStateException("Loan not in PENDING state");
        BigDecimal rate = interestRate != null ? interestRate : defaultInterestRate;
        BigDecimal installment = calcInstallment(approvedAmount, rate, loan.getTermMonths());
        loan.setApprovedAmount(approvedAmount); loan.setInterestRate(rate);
        loan.setMonthlyInstallment(installment); loan.setTotalRepayable(installment.multiply(BigDecimal.valueOf(loan.getTermMonths())));
        loan.setOutstandingBalance(approvedAmount); loan.setStatus(LoanStatus.APPROVED);
        loan.setReviewedBy(admin); loan.setApprovedAt(LocalDateTime.now()); loan.setAdminNotes(notes);
        loan = loanRepository.save(loan);
        disburse(loan);
        notificationService.notifyLoanApproved(loan);
        log.info("Loan {} approved for R{}", loanId, approvedAmount);
        return loan;
    }

    @Transactional
    public Loan reject(UUID loanId, UUID adminId, String reason) {
        Loan loan = findById(loanId);
        User admin = userRepository.findById(adminId).orElseThrow();
        if (loan.getStatus() != LoanStatus.PENDING) throw new IllegalStateException("Loan not in PENDING state");
        loan.setStatus(LoanStatus.REJECTED); loan.setReviewedBy(admin);
        loan.setRejectionReason(reason); loan.setApprovedAt(LocalDateTime.now());
        loan = loanRepository.save(loan);
        notificationService.notifyLoanRejected(loan);
        return loan;
    }

    @Transactional
    public void disburse(Loan loan) {
        walletService.credit(loan.getUser().getId(), loan.getApprovedAmount(), loan.getId(), "LOAN",
            "Loan disbursement - " + loan.getId());
        generateSchedule(loan);
        loan.setStatus(LoanStatus.ACTIVE); loan.setDisbursedAt(LocalDateTime.now());
        loanRepository.save(loan);
        notificationService.notifyLoanDisbursed(loan);
    }

    private void generateSchedule(Loan loan) {
        List<Repayment> schedule = new ArrayList<>();
        BigDecimal balance = loan.getApprovedAmount();
        BigDecimal monthlyRate = loan.getInterestRate().divide(BigDecimal.valueOf(12), 10, RoundingMode.HALF_UP);
        for (int i = 1; i <= loan.getTermMonths(); i++) {
            BigDecimal interest = balance.multiply(monthlyRate).setScale(2, RoundingMode.HALF_UP);
            BigDecimal principal = i == loan.getTermMonths() ? balance :
                loan.getMonthlyInstallment().subtract(interest).setScale(2, RoundingMode.HALF_UP);
            balance = balance.subtract(principal);
            schedule.add(Repayment.builder().loan(loan).installmentNumber(i)
                .dueDate(LocalDate.now().plusMonths(i))
                .principalComponent(principal).interestComponent(interest)
                .totalAmount(principal.add(interest)).paidAmount(BigDecimal.ZERO)
                .status(RepaymentStatus.PENDING).retryCount(0).build());
        }
        repaymentRepository.saveAll(schedule);
        log.info("Generated {} installments for loan {}", schedule.size(), loan.getId());
    }

    @Transactional
    public void markOverdue(UUID loanId) {
        Loan loan = findById(loanId);
        loan.setStatus(LoanStatus.DEFAULTED);
        loanRepository.save(loan);
        notificationService.notifyOverdue(loan);
    }

    public Loan findById(UUID loanId) {
        return loanRepository.findById(loanId).orElseThrow(() -> new IllegalArgumentException("Loan not found: " + loanId));
    }

    public List<Loan> getUserLoans(UUID userId) { return loanRepository.findByUserId(userId); }
    public List<Loan> getPendingLoans() { return loanRepository.findByStatus(LoanStatus.PENDING); }

    public BigDecimal calcInstallment(BigDecimal principal, BigDecimal annualRate, int term) {
        double r = annualRate.doubleValue() / 12, n = term, p = principal.doubleValue();
        return BigDecimal.valueOf(p * (r * Math.pow(1+r,n)) / (Math.pow(1+r,n)-1)).setScale(2, RoundingMode.HALF_UP);
    }
}
