package com.payments.wallet.service;

import com.payments.common.dto.PaymentResultMessage;
import com.payments.common.dto.PaymentType;
import com.payments.wallet.domain.UserPaymentTotal;
import com.payments.wallet.domain.Wallet;
import com.payments.wallet.domain.WalletTransaction;
import com.payments.wallet.repository.UserPaymentTotalRepository;
import com.payments.wallet.repository.WalletRepository;
import com.payments.wallet.repository.WalletTransactionRepository;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.UUID;

@Service
@Slf4j
public class WalletService {

    private final WalletRepository walletRepository;
    private final WalletTransactionRepository txRepository;
    private final UserPaymentTotalRepository totalsRepository;
    private final Counter walletUpdatesCounter;

    public WalletService(WalletRepository walletRepository,
                          WalletTransactionRepository txRepository,
                          UserPaymentTotalRepository totalsRepository,
                          MeterRegistry meterRegistry) {
        this.walletRepository = walletRepository;
        this.txRepository = txRepository;
        this.totalsRepository = totalsRepository;
        this.walletUpdatesCounter = Counter.builder("wallet_updates_total").register(meterRegistry);
    }

    @Transactional
    public Wallet handleSuccess(PaymentResultMessage msg) {
        Wallet wallet = walletRepository.findByMerchantIdAndCurrency(msg.sellerId(), msg.currency())
                .orElseGet(() -> walletRepository.save(Wallet.create(msg.sellerId(), msg.currency())));

        // Idempotency guard via UNIQUE(wallet_id, payment_id, type)
        WalletTransaction.Type type = msg.type() == PaymentType.PAY_IN ? WalletTransaction.Type.CREDIT : WalletTransaction.Type.DEBIT;
        if (txRepository.findByWalletIdAndPaymentIdAndType(wallet.getWalletId(), msg.paymentId(), type).isPresent()) {
            log.debug("Duplicate wallet update for paymentId={} type={} — skipping", msg.paymentId(), type);
            return wallet;
        }

        BigDecimal newBalance;
        if (type == WalletTransaction.Type.CREDIT) {
            newBalance = wallet.credit(msg.amount());
        } else {
            newBalance = wallet.debit(msg.amount());
        }
        walletRepository.save(wallet);
        txRepository.save(WalletTransaction.of(wallet.getWalletId(), msg.paymentId(), type, msg.amount(), newBalance));

        if (msg.type() == PaymentType.PAY_IN) {
            UserPaymentTotal total = totalsRepository
                    .findById(new UserPaymentTotal.Pk(msg.buyerId(), msg.currency()))
                    .orElseGet(() -> UserPaymentTotal.init(msg.buyerId(), msg.currency()));
            total.add(msg.amount());
            totalsRepository.save(total);
        }

        walletUpdatesCounter.increment();
        return wallet;
    }

    @Transactional(readOnly = true)
    public Wallet findByMerchant(UUID merchantId, String currency) {
        return walletRepository.findByMerchantIdAndCurrency(merchantId, currency)
                .orElseThrow(() -> new WalletNotFoundException(merchantId, currency));
    }

    @Transactional(readOnly = true)
    public UserPaymentTotal findUserTotal(UUID userId, String currency) {
        return totalsRepository.findById(new UserPaymentTotal.Pk(userId, currency))
                .orElse(UserPaymentTotal.init(userId, currency));
    }

    public static class WalletNotFoundException extends RuntimeException {
        public WalletNotFoundException(UUID merchantId, String currency) {
            super("Wallet not found for merchant=" + merchantId + " currency=" + currency);
        }
    }
}
