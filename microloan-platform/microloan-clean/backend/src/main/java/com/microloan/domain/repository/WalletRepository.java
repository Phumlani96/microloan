package com.microloan.domain.repository;
import com.microloan.domain.entity.WalletAccount;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.*;
@Repository
public interface WalletRepository extends JpaRepository<WalletAccount, UUID> {
    Optional<WalletAccount> findByUserId(UUID userId);
    Optional<WalletAccount> findByAccountNumber(String accountNumber);
}
