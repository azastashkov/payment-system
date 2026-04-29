package com.payments.wallet.repository;

import com.payments.wallet.domain.WalletTransaction;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface WalletTransactionRepository extends JpaRepository<WalletTransaction, UUID> {

    Optional<WalletTransaction> findByWalletIdAndPaymentIdAndType(UUID walletId, UUID paymentId, WalletTransaction.Type type);
}
