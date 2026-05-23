package com.microloan.application.service;
import com.microloan.domain.entity.*;
import com.microloan.domain.enums.TransactionType;
import com.microloan.domain.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.util.UUID;

@Service @RequiredArgsConstructor @Slf4j
public class WalletService {
    private final WalletRepository walletRepository;
    private final LedgerRepository ledgerRepository;
    private final UserRepository userRepository;

    public WalletAccount getWallet(UUID userId) {
        return walletRepository.findByUserId(userId)
            .orElseThrow(() -> new IllegalStateException("Wallet not found for user: " + userId));
    }

    @Transactional
    public LedgerTransaction credit(UUID userId, BigDecimal amount, UUID refId,
                                    String refType, String description) {
        WalletAccount wallet = getWallet(userId);
        BigDecimal before = wallet.getBalance();
        BigDecimal after = before.add(amount);
        wallet.setBalance(after);
        walletRepository.save(wallet);
        return appendLedger(wallet, TransactionType.CREDIT, amount, before, after, refId, refType, description, userId);
    }

    @Transactional
    public LedgerTransaction debit(UUID userId, BigDecimal amount, UUID refId,
                                   String refType, String description) {
        WalletAccount wallet = getWallet(userId);
        BigDecimal before = wallet.getBalance();
        if (before.compareTo(amount) < 0)
            throw new InsufficientFundsException("Insufficient balance. Required: R" + amount + ", Available: R" + before);
        BigDecimal after = before.subtract(amount);
        wallet.setBalance(after);
        walletRepository.save(wallet);
        return appendLedger(wallet, TransactionType.DEBIT, amount, before, after, refId, refType, description, userId);
    }

    @Transactional
    public LedgerTransaction adjustment(UUID userId, BigDecimal amount, boolean isCredit,
                                        UUID refId, String description) {
        WalletAccount wallet = getWallet(userId);
        BigDecimal before = wallet.getBalance();
        BigDecimal after = isCredit ? before.add(amount) : before.subtract(amount);
        wallet.setBalance(after);
        walletRepository.save(wallet);
        return appendLedger(wallet, TransactionType.ADJUSTMENT, amount, before, after, refId, "ADJUSTMENT", description, userId);
    }

    private LedgerTransaction appendLedger(WalletAccount wallet, TransactionType type,
        BigDecimal amount, BigDecimal before, BigDecimal after,
        UUID refId, String refType, String description, UUID createdBy) {
        LedgerTransaction entry = LedgerTransaction.builder()
            .wallet(wallet).type(type).amount(amount)
            .balanceBefore(before).balanceAfter(after)
            .referenceId(refId).referenceType(refType)
            .description(description).createdBy(createdBy).build();
        entry = ledgerRepository.save(entry);
        log.info("Ledger: {} R{} on {} (before:{} after:{})", type, amount, wallet.getAccountNumber(), before, after);
        return entry;
    }

    public Page<LedgerTransaction> getLedger(UUID userId, Pageable pageable) {
        return ledgerRepository.findByWalletIdOrderByCreatedAtDesc(getWallet(userId).getId(), pageable);
    }

    public static class InsufficientFundsException extends RuntimeException {
        public InsufficientFundsException(String message) { super(message); }
    }
}
