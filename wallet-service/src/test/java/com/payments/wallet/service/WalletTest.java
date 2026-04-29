package com.payments.wallet.service;

import com.payments.wallet.domain.Wallet;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class WalletTest {

    @Test
    void creditIncreasesBalance() {
        Wallet wallet = Wallet.create(UUID.randomUUID(), "USD");
        wallet.credit(new BigDecimal("100.00"));
        assertThat(wallet.getBalance()).isEqualByComparingTo("100.00");
    }

    @Test
    void debitDecreasesBalance() {
        Wallet wallet = Wallet.create(UUID.randomUUID(), "USD");
        wallet.credit(new BigDecimal("100.00"));
        wallet.debit(new BigDecimal("40.00"));
        assertThat(wallet.getBalance()).isEqualByComparingTo("60.00");
    }

    @Test
    void debitFailsOnInsufficientFunds() {
        Wallet wallet = Wallet.create(UUID.randomUUID(), "USD");
        wallet.credit(new BigDecimal("10.00"));
        assertThatThrownBy(() -> wallet.debit(new BigDecimal("20.00")))
                .isInstanceOf(Wallet.InsufficientFundsException.class);
    }

    @Test
    void creditRejectsNegative() {
        Wallet wallet = Wallet.create(UUID.randomUUID(), "USD");
        assertThatThrownBy(() -> wallet.credit(new BigDecimal("-1.00")))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
