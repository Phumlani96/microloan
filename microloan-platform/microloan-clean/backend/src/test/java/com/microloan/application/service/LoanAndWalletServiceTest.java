package com.microloan.application.service;

import com.microloan.domain.entity.*;
import com.microloan.domain.enums.*;
import com.microloan.domain.repository.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.*;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

// ================================================================
// LoanServiceTest
// ================================================================
@ExtendWith(MockitoExtension.class)
@DisplayName("LoanService — Unit Tests")
class LoanServiceTest {

    @Mock private LoanRepository loanRepository;
    @Mock private RepaymentRepository repaymentRepository;
    @Mock private AffordabilityRepository affordabilityRepository;
    @Mock private RiskScoreRepository riskScoreRepository;
    @Mock private UserRepository userRepository;
    @Mock private WalletService walletService;
    @Mock private NotificationService notificationService;

    @InjectMocks private LoanService loanService;

    private User borrower;
    private AffordabilityProfile eligibleProfile;

    @BeforeEach
    void setUp() {
        borrower = User.builder()
            .id(UUID.randomUUID())
            .email("borrower@test.com")
            .fullName("Test Borrower")
            .role(UserRole.BORROWER)
            .build();

        eligibleProfile = AffordabilityProfile.builder()
            .user(borrower)
            .avgMonthlyIncome(new BigDecimal("30000"))
            .avgMonthlyExpenses(new BigDecimal("15000"))
            .disposableIncome(new BigDecimal("15000"))
            .maxRepaymentAmount(new BigDecimal("4500"))
            .maxLoanAmount(new BigDecimal("45000"))
            .eligible(true)
            .overdraftCount(0)
            .build();
    }

    @Nested
    @DisplayName("Loan Application")
    class LoanApplication {

        @Test
        @DisplayName("Should successfully apply for loan within eligible limit")
        void shouldApplySuccessfully() {
            when(userRepository.findById(borrower.getId())).thenReturn(Optional.of(borrower));
            when(affordabilityRepository.findTopByUserIdOrderByCalculatedAtDesc(borrower.getId()))
                .thenReturn(Optional.of(eligibleProfile));
            Loan savedLoan = Loan.builder().id(UUID.randomUUID()).status(LoanStatus.PENDING).build();
            when(loanRepository.save(any(Loan.class))).thenReturn(savedLoan);

            Loan result = loanService.apply(borrower.getId(), new BigDecimal("20000"), 12, "Business");

            assertThat(result.getStatus()).isEqualTo(LoanStatus.PENDING);
            verify(loanRepository).save(any(Loan.class));
        }

        @Test
        @DisplayName("Should reject if no affordability profile exists")
        void shouldRejectIfNoAffordabilityProfile() {
            when(userRepository.findById(borrower.getId())).thenReturn(Optional.of(borrower));
            when(affordabilityRepository.findTopByUserIdOrderByCalculatedAtDesc(borrower.getId()))
                .thenReturn(Optional.empty());

            assertThatThrownBy(() ->
                loanService.apply(borrower.getId(), new BigDecimal("10000"), 6, "Personal")
            ).isInstanceOf(IllegalStateException.class)
             .hasMessageContaining("bank statements");
        }

        @Test
        @DisplayName("Should reject if amount exceeds eligible limit")
        void shouldRejectIfAmountExceedsLimit() {
            when(userRepository.findById(borrower.getId())).thenReturn(Optional.of(borrower));
            when(affordabilityRepository.findTopByUserIdOrderByCalculatedAtDesc(borrower.getId()))
                .thenReturn(Optional.of(eligibleProfile));

            // Try to borrow more than max eligible (R45000)
            assertThatThrownBy(() ->
                loanService.apply(borrower.getId(), new BigDecimal("100000"), 12, "Business")
            ).isInstanceOf(IllegalArgumentException.class)
             .hasMessageContaining("exceeds your eligible limit");
        }

        @Test
        @DisplayName("Should reject ineligible borrower")
        void shouldRejectIneligibleBorrower() {
            eligibleProfile.setEligible(false);
            eligibleProfile.setRejectionReason("Negative disposable income");

            when(userRepository.findById(borrower.getId())).thenReturn(Optional.of(borrower));
            when(affordabilityRepository.findTopByUserIdOrderByCalculatedAtDesc(borrower.getId()))
                .thenReturn(Optional.of(eligibleProfile));

            assertThatThrownBy(() ->
                loanService.apply(borrower.getId(), new BigDecimal("10000"), 6, "Personal")
            ).isInstanceOf(IllegalStateException.class);
        }
    }

    @Nested
    @DisplayName("Monthly Installment Calculation")
    class InstallmentCalculation {

        @Test
        @DisplayName("PMT formula should compute correct installment")
        void shouldCalculateCorrectInstallment() {
            // R10,000 at 18% for 12 months → ~R916.79
            BigDecimal result = loanService.calculateMonthlyInstallment(
                new BigDecimal("10000"), new BigDecimal("0.18"), 12);

            assertThat(result).isBetween(new BigDecimal("910"), new BigDecimal("920"));
        }

        @Test
        @DisplayName("Total repayable should exceed principal due to interest")
        void totalRepayableShouldExceedPrincipal() {
            BigDecimal principal = new BigDecimal("10000");
            BigDecimal installment = loanService.calculateMonthlyInstallment(
                principal, new BigDecimal("0.18"), 12);
            BigDecimal total = installment.multiply(BigDecimal.valueOf(12));

            assertThat(total).isGreaterThan(principal);
        }
    }

    @Nested
    @DisplayName("Admin Approval Flow")
    class AdminApprovalFlow {

        @Test
        @DisplayName("Should transition loan from PENDING to ACTIVE after approval and disbursement")
        void shouldActivateLoanAfterApproval() {
            UUID loanId = UUID.randomUUID();
            UUID adminId = UUID.randomUUID();
            User admin = User.builder().id(adminId).role(UserRole.ADMIN).build();

            Loan pendingLoan = Loan.builder()
                .id(loanId)
                .user(borrower)
                .requestedAmount(new BigDecimal("10000"))
                .termMonths(6)
                .status(LoanStatus.PENDING)
                .build();

            when(loanRepository.findById(loanId)).thenReturn(Optional.of(pendingLoan));
            when(userRepository.findById(adminId)).thenReturn(Optional.of(admin));
            when(loanRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
            doNothing().when(notificationService).notifyLoanApproved(any());
            doNothing().when(notificationService).notifyLoanDisbursed(any());
            when(walletService.credit(any(), any(), any(), any(), any())).thenReturn(null);

            Loan result = loanService.approve(loanId, adminId, new BigDecimal("10000"), null, "Approved");

            assertThat(result.getStatus()).isEqualTo(LoanStatus.ACTIVE);
            assertThat(result.getDisbursedAt()).isNotNull();
        }
    }
}

// ================================================================
// WalletServiceTest
// ================================================================
@ExtendWith(MockitoExtension.class)
@DisplayName("WalletService — Unit Tests")
class WalletServiceTest {

    @Mock private WalletRepository walletRepository;
    @Mock private LedgerRepository ledgerRepository;
    @Mock private UserRepository userRepository;

    @InjectMocks private WalletService walletService;

    private UUID userId;
    private WalletAccount wallet;

    @BeforeEach
    void setUp() {
        userId = UUID.randomUUID();
        wallet = WalletAccount.builder()
            .id(UUID.randomUUID())
            .accountNumber("MLW-00000001")
            .balance(new BigDecimal("5000.00"))
            .currency("ZAR")
            .build();
    }

    @Test
    @DisplayName("Credit should increase balance and write ledger entry")
    void creditShouldIncreaseBalance() {
        when(walletRepository.findByUserId(userId)).thenReturn(Optional.of(wallet));
        when(walletRepository.save(any())).thenReturn(wallet);
        when(ledgerRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        walletService.credit(userId, new BigDecimal("2000"), UUID.randomUUID(), "LOAN", "Test credit");

        assertThat(wallet.getBalance()).isEqualByComparingTo(new BigDecimal("7000.00"));
        verify(ledgerRepository).save(any(LedgerTransaction.class));
    }

    @Test
    @DisplayName("Debit should decrease balance and write ledger entry")
    void debitShouldDecreaseBalance() {
        when(walletRepository.findByUserId(userId)).thenReturn(Optional.of(wallet));
        when(walletRepository.save(any())).thenReturn(wallet);
        when(ledgerRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        walletService.debit(userId, new BigDecimal("1000"), UUID.randomUUID(), "REPAYMENT", "Test debit");

        assertThat(wallet.getBalance()).isEqualByComparingTo(new BigDecimal("4000.00"));
    }

    @Test
    @DisplayName("Should throw InsufficientFundsException when balance is too low")
    void shouldThrowOnInsufficientFunds() {
        when(walletRepository.findByUserId(userId)).thenReturn(Optional.of(wallet));

        assertThatThrownBy(() ->
            walletService.debit(userId, new BigDecimal("10000"), UUID.randomUUID(), "REPAYMENT", "Too much")
        ).isInstanceOf(WalletService.InsufficientFundsException.class)
         .hasMessageContaining("Insufficient");
    }

    @Test
    @DisplayName("Balance should be exactly correct after multiple operations")
    void balanceShouldBeExactAfterMultipleOps() {
        when(walletRepository.findByUserId(userId)).thenReturn(Optional.of(wallet));
        when(walletRepository.save(any())).thenReturn(wallet);
        when(ledgerRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        walletService.credit(userId, new BigDecimal("1000"), UUID.randomUUID(), "LOAN", "Disburse");
        walletService.debit(userId, new BigDecimal("500"), UUID.randomUUID(), "REPAYMENT", "Payment 1");
        walletService.debit(userId, new BigDecimal("500"), UUID.randomUUID(), "REPAYMENT", "Payment 2");

        // Started at R5000, +R1000, -R500, -R500 = R5000
        assertThat(wallet.getBalance()).isEqualByComparingTo(new BigDecimal("5000.00"));
    }
}
