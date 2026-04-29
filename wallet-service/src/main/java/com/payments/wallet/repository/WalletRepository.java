package com.payments.wallet.repository;

import com.payments.wallet.domain.Wallet;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface WalletRepository extends JpaRepository<Wallet, UUID> {

    Optional<Wallet> findByMerchantIdAndCurrency(UUID merchantId, String currency);
}
