package com.microloan.application.service;
import com.microloan.domain.entity.*;
import com.microloan.domain.enums.RiskLevel;
import com.microloan.domain.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;

@Service @RequiredArgsConstructor @Slf4j
public class RiskScoringEngine {
    private final RiskScoreRepository riskScoreRepository;
    private final UserRepository userRepository;

    @Transactional
    public RiskScore generateAndSave(UUID userId, AffordabilityProfile profile, List<BankTransaction> transactions) {
        User user = userRepository.findById(userId).orElseThrow(() -> new IllegalArgumentException("User not found"));
        RiskScore score = calculate(user, profile, transactions);
        score = riskScoreRepository.save(score);
        log.info("Risk score for user {}: {} ({})", userId, score.getScore(), score.getRiskLevel());
        return score;
    }

    public RiskScore calculate(User user, AffordabilityProfile profile, List<BankTransaction> transactions) {
        int stabilityPoints = profile.getIncomeStabilityScore() != null ? (int)(profile.getIncomeStabilityScore() / 100.0 * 25) : 10;
        int overdraftPenalty = Math.min(profile.getOverdraftCount() != null ? profile.getOverdraftCount() * 5 : 0, 25);
        int overdraftPoints = 25 - overdraftPenalty;

        BigDecimal debtRatio = BigDecimal.ZERO;
        if (profile.getAvgMonthlyIncome() != null && profile.getAvgMonthlyIncome().compareTo(BigDecimal.ZERO) > 0) {
            debtRatio = profile.getAvgMonthlyExpenses().divide(profile.getAvgMonthlyIncome(), 4, RoundingMode.HALF_UP);
        }
        int debtRatioPoints = calcDebtPoints(debtRatio);
        int savingsPoints = calcSavings(transactions);

        int total = Math.max(0, Math.min(100, stabilityPoints + overdraftPoints + debtRatioPoints + savingsPoints));
        RiskLevel level = total >= 70 ? RiskLevel.LOW_RISK : total >= 40 ? RiskLevel.MEDIUM_RISK : RiskLevel.HIGH_RISK;

        return RiskScore.builder().user(user).score(total).riskLevel(level)
            .incomeStability(stabilityPoints).overdraftPenalty(overdraftPenalty)
            .debtRatioScore(debtRatioPoints).savingsBehavior(savingsPoints).debtRatio(debtRatio)
            .scoreBreakdown(String.format(
                "{\"incomeStability\":%d,\"overdraftPenalty\":%d,\"debtRatioScore\":%d,\"savingsBehavior\":%d,\"totalScore\":%d,\"debtRatio\":\"%.2f\"}",
                stabilityPoints, overdraftPenalty, debtRatioPoints, savingsPoints, total, debtRatio.doubleValue()))
            .build();
    }

    private int calcDebtPoints(BigDecimal dr) {
        double d = dr.doubleValue();
        if (d <= 0.30) return 25; if (d <= 0.50) return 20;
        if (d <= 0.65) return 12; if (d <= 0.80) return 6; return 0;
    }

    private int calcSavings(List<BankTransaction> txns) {
        long credits = txns.stream().filter(t -> "CREDIT".equals(t.getDirection()) && !t.isSalary()
            && t.getAmount().compareTo(new BigDecimal("500")) > 0).count();
        long negBal = txns.stream().filter(t -> t.getRunningBalance() != null
            && t.getRunningBalance().compareTo(BigDecimal.ZERO) < 0).count();
        return Math.max(0, Math.min(25, 10 + (int)credits * 3 - (int)negBal * 2));
    }
}
