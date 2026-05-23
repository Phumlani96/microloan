package com.microloan.application.service;

import com.microloan.domain.entity.*;
import com.microloan.domain.enums.TransactionCategory;
import com.microloan.domain.repository.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("AffordabilityEngine — Unit Tests")
class AffordabilityEngineTest {

    @Mock private BankTransactionRepository bankTransactionRepository;
    @Mock private AffordabilityRepository affordabilityRepository;
    @Mock private UserRepository userRepository;
    @Mock private RiskScoringEngine riskScoringEngine;

    @InjectMocks private AffordabilityEngine engine;

    private User testUser;

    @BeforeEach
    void setUp() {
        testUser = User.builder()
            .id(UUID.randomUUID())
            .email("test@example.com")
            .fullName("Test User")
            .build();
    }

    @Nested
    @DisplayName("Income Calculation")
    class IncomeCalculation {

        @Test
        @DisplayName("Should correctly average salary credits across 3 months")
        void shouldAverageSalaryCorrectly() {
            List<BankTransaction> transactions = createSalaryTransactions(
                new BigDecimal("30000"), new BigDecimal("30000"), new BigDecimal("30000")
            );

            AffordabilityProfile profile = engine.calculate(testUser, transactions);

            assertThat(profile.getAvgMonthlyIncome())
                .isEqualByComparingTo(new BigDecimal("30000.00"));
        }

        @Test
        @DisplayName("Should detect irregular income correctly")
        void shouldHandleIrregularIncome() {
            List<BankTransaction> transactions = createSalaryTransactions(
                new BigDecimal("40000"), new BigDecimal("10000"), new BigDecimal("35000")
            );

            AffordabilityProfile profile = engine.calculate(testUser, transactions);

            assertThat(profile.getAvgMonthlyIncome())
                .isGreaterThan(BigDecimal.ZERO);
            assertThat(profile.getIncomeStabilityScore())
                .isLessThan(80); // Irregular income → lower stability
        }

        @Test
        @DisplayName("Should return zero income if no salary credits found")
        void shouldReturnZeroForNoSalary() {
            List<BankTransaction> transactions = List.of(
                createDebitTx("GROCERY STORE", new BigDecimal("500"), LocalDate.now())
            );

            AffordabilityProfile profile = engine.calculate(testUser, transactions);

            assertThat(profile.getAvgMonthlyIncome()).isEqualByComparingTo(BigDecimal.ZERO);
        }
    }

    @Nested
    @DisplayName("Eligibility Decisions")
    class EligibilityDecisions {

        @Test
        @DisplayName("Should approve eligible user with stable income")
        void shouldApproveEligibleUser() {
            List<BankTransaction> transactions = buildHealthyTransactions();

            AffordabilityProfile profile = engine.calculate(testUser, transactions);

            assertThat(profile.getEligible()).isTrue();
            assertThat(profile.getRejectionReason()).isNull();
        }

        @Test
        @DisplayName("Should reject when expenses exceed income")
        void shouldRejectNegativeCashFlow() {
            List<BankTransaction> transactions = new ArrayList<>();
            // Income: R5000, Expenses: R7000 → negative disposable
            transactions.add(createCreditTx("SALARY", new BigDecimal("5000"), LocalDate.now().minusMonths(1)));
            transactions.add(createDebitTx("RENT", new BigDecimal("4000"), LocalDate.now().minusMonths(1)));
            transactions.add(createDebitTx("GROCERIES", new BigDecimal("3000"), LocalDate.now().minusMonths(1)));

            AffordabilityProfile profile = engine.calculate(testUser, transactions);

            assertThat(profile.getEligible()).isFalse();
            assertThat(profile.getRejectionReason()).isNotBlank();
        }

        @Test
        @DisplayName("Should reject when overdrafts exceed allowed limit")
        void shouldRejectExcessiveOverdrafts() {
            List<BankTransaction> transactions = buildHealthyTransactions();

            // Add 3+ overdraft transactions
            for (int i = 0; i < 5; i++) {
                BankTransaction tx = createDebitTx("PAYMENT", new BigDecimal("100"), LocalDate.now().minusDays(i));
                tx.setOverdraft(true);
                tx.setRunningBalance(new BigDecimal("-200"));
                transactions.add(tx);
            }

            AffordabilityProfile profile = engine.calculate(testUser, transactions);

            assertThat(profile.getEligible()).isFalse();
            assertThat(profile.getOverdraftCount()).isGreaterThan(2);
        }

        @Test
        @DisplayName("Should reject when income below minimum threshold")
        void shouldRejectBelowMinimumIncome() {
            List<BankTransaction> transactions = new ArrayList<>();
            transactions.add(createCreditTx("SALARY", new BigDecimal("2000"), LocalDate.now().minusMonths(1)));
            transactions.add(createDebitTx("EXPENSES", new BigDecimal("500"), LocalDate.now().minusMonths(1)));

            AffordabilityProfile profile = engine.calculate(testUser, transactions);

            // R2000 is below default min income of R5000
            assertThat(profile.getEligible()).isFalse();
        }
    }

    @Nested
    @DisplayName("Max Repayment & Loan Calculation")
    class MaxRepaymentCalculation {

        @Test
        @DisplayName("Should cap repayment at 30% of disposable income")
        void shouldCapRepaymentAt30Percent() {
            List<BankTransaction> transactions = buildHealthyTransactions();

            AffordabilityProfile profile = engine.calculate(testUser, transactions);

            BigDecimal expectedMax = profile.getDisposableIncome()
                .multiply(new BigDecimal("0.30"));

            assertThat(profile.getMaxRepaymentAmount())
                .isEqualByComparingTo(expectedMax.setScale(2, java.math.RoundingMode.HALF_UP));
        }

        @Test
        @DisplayName("Should return zero max repayment for negative disposable income")
        void shouldReturnZeroMaxRepaymentForNegativeDisposable() {
            List<BankTransaction> transactions = new ArrayList<>();
            transactions.add(createCreditTx("SALARY", new BigDecimal("5000"), LocalDate.now().minusMonths(1)));
            transactions.add(createDebitTx("ALL_EXPENSES", new BigDecimal("6000"), LocalDate.now().minusMonths(1)));

            AffordabilityProfile profile = engine.calculate(testUser, transactions);

            assertThat(profile.getMaxRepaymentAmount()).isEqualByComparingTo(BigDecimal.ZERO);
        }
    }

    // ---- Helpers ----

    private List<BankTransaction> buildHealthyTransactions() {
        List<BankTransaction> txns = new ArrayList<>();
        for (int m = 1; m <= 3; m++) {
            txns.add(createCreditTx("SALARY ABC CORP", new BigDecimal("30000"), LocalDate.now().minusMonths(m)));
            txns.add(createDebitTx("RENT", new BigDecimal("8000"), LocalDate.now().minusMonths(m)));
            txns.add(createDebitTx("GROCERIES", new BigDecimal("3000"), LocalDate.now().minusMonths(m)));
            txns.add(createDebitTx("TRANSPORT", new BigDecimal("1500"), LocalDate.now().minusMonths(m)));
        }
        return txns;
    }

    private List<BankTransaction> createSalaryTransactions(BigDecimal... amounts) {
        List<BankTransaction> txns = new ArrayList<>();
        for (int i = 0; i < amounts.length; i++) {
            txns.add(createCreditTx("SALARY PAYMENT", amounts[i], LocalDate.now().minusMonths(i + 1)));
            txns.add(createDebitTx("EXPENSES", amounts[i].multiply(new BigDecimal("0.4")),
                LocalDate.now().minusMonths(i + 1)));
        }
        return txns;
    }

    private BankTransaction createCreditTx(String desc, BigDecimal amount, LocalDate date) {
        return BankTransaction.builder()
            .user(testUser)
            .transactionDate(date)
            .description(desc)
            .amount(amount)
            .direction("CREDIT")
            .category(desc.toUpperCase().contains("SALARY") ? TransactionCategory.SALARY : TransactionCategory.OTHER)
            .isSalary(desc.toUpperCase().contains("SALARY"))
            .isOverdraft(false)
            .runningBalance(amount)
            .build();
    }

    private BankTransaction createDebitTx(String desc, BigDecimal amount, LocalDate date) {
        return BankTransaction.builder()
            .user(testUser)
            .transactionDate(date)
            .description(desc)
            .amount(amount)
            .direction("DEBIT")
            .category(TransactionCategory.OTHER)
            .isSalary(false)
            .isOverdraft(false)
            .runningBalance(BigDecimal.ZERO)
            .build();
    }
}
