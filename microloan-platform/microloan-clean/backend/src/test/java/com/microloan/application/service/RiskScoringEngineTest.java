package com.microloan.application.service;

import com.microloan.domain.entity.*;
import com.microloan.domain.enums.RiskLevel;
import com.microloan.domain.repository.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.*;

import static org.assertj.core.api.Assertions.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("RiskScoringEngine — Unit Tests")
class RiskScoringEngineTest {

    @Mock private RiskScoreRepository riskScoreRepository;
    @Mock private UserRepository userRepository;

    @InjectMocks private RiskScoringEngine engine;

    private User testUser;

    @BeforeEach
    void setUp() {
        testUser = User.builder()
            .id(UUID.randomUUID())
            .email("borrower@test.com")
            .fullName("Test Borrower")
            .build();
    }

    @Test
    @DisplayName("LOW_RISK: stable income, no overdrafts, low debt ratio")
    void shouldClassifyAsLowRisk() {
        AffordabilityProfile profile = AffordabilityProfile.builder()
            .user(testUser)
            .avgMonthlyIncome(new BigDecimal("30000"))
            .avgMonthlyExpenses(new BigDecimal("12000"))
            .disposableIncome(new BigDecimal("18000"))
            .overdraftCount(0)
            .incomeStabilityScore(90)
            .build();

        RiskScore score = engine.calculate(testUser, profile, Collections.emptyList());

        assertThat(score.getScore()).isGreaterThanOrEqualTo(70);
        assertThat(score.getRiskLevel()).isEqualTo(RiskLevel.LOW_RISK);
    }

    @Test
    @DisplayName("HIGH_RISK: unstable income, many overdrafts, high debt ratio")
    void shouldClassifyAsHighRisk() {
        AffordabilityProfile profile = AffordabilityProfile.builder()
            .user(testUser)
            .avgMonthlyIncome(new BigDecimal("8000"))
            .avgMonthlyExpenses(new BigDecimal("7500"))
            .disposableIncome(new BigDecimal("500"))
            .overdraftCount(8)
            .incomeStabilityScore(15)
            .build();

        RiskScore score = engine.calculate(testUser, profile, Collections.emptyList());

        assertThat(score.getScore()).isLessThan(40);
        assertThat(score.getRiskLevel()).isEqualTo(RiskLevel.HIGH_RISK);
    }

    @Test
    @DisplayName("MEDIUM_RISK: moderate indicators")
    void shouldClassifyAsMediumRisk() {
        AffordabilityProfile profile = AffordabilityProfile.builder()
            .user(testUser)
            .avgMonthlyIncome(new BigDecimal("15000"))
            .avgMonthlyExpenses(new BigDecimal("10000"))
            .disposableIncome(new BigDecimal("5000"))
            .overdraftCount(2)
            .incomeStabilityScore(55)
            .build();

        RiskScore score = engine.calculate(testUser, profile, Collections.emptyList());

        assertThat(score.getScore()).isBetween(40, 69);
        assertThat(score.getRiskLevel()).isEqualTo(RiskLevel.MEDIUM_RISK);
    }

    @Test
    @DisplayName("Score should always be between 0 and 100")
    void scoreShouldAlwaysBeBounded() {
        AffordabilityProfile worstCase = AffordabilityProfile.builder()
            .user(testUser)
            .avgMonthlyIncome(new BigDecimal("1000"))
            .avgMonthlyExpenses(new BigDecimal("5000"))
            .disposableIncome(new BigDecimal("-4000"))
            .overdraftCount(100)
            .incomeStabilityScore(0)
            .build();

        RiskScore score = engine.calculate(testUser, worstCase, Collections.emptyList());

        assertThat(score.getScore()).isBetween(0, 100);
    }

    @Test
    @DisplayName("Score breakdown JSON should be populated")
    void scoreBreakdownShouldBePopulated() {
        AffordabilityProfile profile = AffordabilityProfile.builder()
            .user(testUser)
            .avgMonthlyIncome(new BigDecimal("20000"))
            .avgMonthlyExpenses(new BigDecimal("10000"))
            .disposableIncome(new BigDecimal("10000"))
            .overdraftCount(0)
            .incomeStabilityScore(80)
            .build();

        RiskScore score = engine.calculate(testUser, profile, Collections.emptyList());

        assertThat(score.getScoreBreakdown()).isNotBlank();
        assertThat(score.getScoreBreakdown()).contains("totalScore");
        assertThat(score.getScoreBreakdown()).contains("debtRatio");
    }
}
