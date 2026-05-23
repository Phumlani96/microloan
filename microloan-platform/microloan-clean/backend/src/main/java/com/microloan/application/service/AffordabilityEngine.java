package com.microloan.application.service;
import com.microloan.domain.entity.*;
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
import java.util.stream.*;

@Service @RequiredArgsConstructor @Slf4j
public class AffordabilityEngine {
    private final BankTransactionRepository bankTransactionRepository;
    private final AffordabilityRepository affordabilityRepository;
    private final UserRepository userRepository;
    private final RiskScoringEngine riskScoringEngine;

    @Value("${app.loan.max-affordability-ratio:0.30}") private BigDecimal maxAffordabilityRatio;
    @Value("${app.loan.max-overdraft-allowed:2}") private int maxOverdraftAllowed;
    @Value("${app.loan.min-income:5000.00}") private BigDecimal minIncome;
    @Value("${app.loan.default-interest-rate:0.18}") private BigDecimal defaultInterestRate;

    @Transactional
    public AffordabilityProfile calculateAndSave(UUID userId) {
        User user = userRepository.findById(userId).orElseThrow(() -> new IllegalArgumentException("User not found"));
        LocalDate from = LocalDate.now().minusMonths(6).withDayOfMonth(1);
        List<BankTransaction> txns = bankTransactionRepository.findByUserIdAndTransactionDateBetween(userId, from, LocalDate.now());
        if (txns.isEmpty()) throw new IllegalStateException("No bank transactions found. Upload bank statements first.");
        AffordabilityProfile profile = calculate(user, txns);
        profile = affordabilityRepository.save(profile);
        riskScoringEngine.generateAndSave(userId, profile, txns);
        log.info("Affordability for user {}: eligible={}, disposable={}", userId, profile.getEligible(), profile.getDisposableIncome());
        return profile;
    }

    public AffordabilityProfile calculate(User user, List<BankTransaction> txns) {
        Map<YearMonth, List<BankTransaction>> byMonth = txns.stream()
            .collect(Collectors.groupingBy(t -> YearMonth.from(t.getTransactionDate())));
        int monthCount = Math.max(byMonth.size(), 1);

        BigDecimal totalIncome = txns.stream()
            .filter(t -> "CREDIT".equals(t.getDirection()) && t.isSalary())
            .map(BankTransaction::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal avgIncome = totalIncome.divide(BigDecimal.valueOf(monthCount), 2, RoundingMode.HALF_UP);

        BigDecimal totalExpenses = txns.stream()
            .filter(t -> "DEBIT".equals(t.getDirection()))
            .map(BankTransaction::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal avgExpenses = totalExpenses.divide(BigDecimal.valueOf(monthCount), 2, RoundingMode.HALF_UP);

        BigDecimal disposable = avgIncome.subtract(avgExpenses);
        BigDecimal maxRepayment = disposable.compareTo(BigDecimal.ZERO) > 0
            ? disposable.multiply(maxAffordabilityRatio).setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO;
        BigDecimal maxLoan = calcMaxLoan(maxRepayment, 12, defaultInterestRate);

        long overdraftCount = txns.stream().filter(BankTransaction::isOverdraft).count();
        int stability = calcStability(byMonth);

        List<String> reasons = new ArrayList<>();
        if (avgIncome.compareTo(minIncome) < 0) reasons.add("Income below minimum R" + minIncome);
        if (disposable.compareTo(BigDecimal.ZERO) <= 0) reasons.add("Negative disposable income");
        if (overdraftCount > maxOverdraftAllowed) reasons.add("Excessive overdrafts (" + overdraftCount + ")");
        if (stability < 30) reasons.add("Unstable income pattern");
        if (avgExpenses.compareTo(avgIncome.multiply(new BigDecimal("0.90"))) > 0) reasons.add("Expenses exceed 90% of income");
        boolean eligible = reasons.isEmpty();

        return AffordabilityProfile.builder().user(user)
            .avgMonthlyIncome(avgIncome).avgMonthlyExpenses(avgExpenses)
            .disposableIncome(disposable).maxRepaymentAmount(maxRepayment).maxLoanAmount(maxLoan)
            .overdraftCount((int) overdraftCount).monthsAnalyzed(monthCount)
            .incomeStabilityScore(stability).eligible(eligible)
            .rejectionReason(eligible ? null : String.join("; ", reasons)).build();
    }

    private BigDecimal calcMaxLoan(BigDecimal monthlyPmt, int n, BigDecimal annualRate) {
        if (monthlyPmt.compareTo(BigDecimal.ZERO) <= 0) return BigDecimal.ZERO;
        double r = annualRate.doubleValue() / 12;
        return monthlyPmt.multiply(BigDecimal.valueOf((1 - Math.pow(1 + r, -n)) / r)).setScale(2, RoundingMode.HALF_UP);
    }

    private int calcStability(Map<YearMonth, List<BankTransaction>> byMonth) {
        List<BigDecimal> incomes = byMonth.values().stream()
            .map(m -> m.stream().filter(t -> "CREDIT".equals(t.getDirection()) && t.isSalary())
                .map(BankTransaction::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add))
            .filter(i -> i.compareTo(BigDecimal.ZERO) > 0).collect(Collectors.toList());
        if (incomes.size() < 2) return 50;
        BigDecimal mean = incomes.stream().reduce(BigDecimal.ZERO, BigDecimal::add)
            .divide(BigDecimal.valueOf(incomes.size()), 2, RoundingMode.HALF_UP);
        if (mean.compareTo(BigDecimal.ZERO) == 0) return 0;
        double variance = incomes.stream().mapToDouble(i -> { double d = i.subtract(mean).doubleValue(); return d * d; }).average().orElse(0);
        double cv = Math.sqrt(variance) / mean.doubleValue();
        return (int) Math.max(0, Math.min(100, 100 - cv * 100));
    }
}
