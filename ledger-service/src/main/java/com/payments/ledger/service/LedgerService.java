package com.payments.ledger.service;

import com.payments.common.dto.PaymentResultMessage;
import com.payments.common.dto.PaymentType;
import com.payments.ledger.domain.Account;
import com.payments.ledger.domain.AccountType;
import com.payments.ledger.domain.JournalEntry;
import com.payments.ledger.domain.JournalLine;
import com.payments.ledger.repository.AccountRepository;
import com.payments.ledger.repository.JournalEntryRepository;
import com.payments.ledger.repository.JournalLineRepository;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Service
@Slf4j
public class LedgerService {

    private final AccountRepository accounts;
    private final JournalEntryRepository entries;
    private final JournalLineRepository lines;
    private final Counter ledgerEntriesCounter;

    public LedgerService(AccountRepository accounts, JournalEntryRepository entries, JournalLineRepository lines,
                          MeterRegistry meterRegistry) {
        this.accounts = accounts;
        this.entries = entries;
        this.lines = lines;
        this.ledgerEntriesCounter = Counter.builder("ledger_entries_total").register(meterRegistry);
    }

    @Transactional
    public JournalEntry recordSuccess(PaymentResultMessage msg) {
        String currency = msg.currency();
        // Resolve or create accounts
        Account customer = upsert(AccountType.CUSTOMER, msg.buyerId(), currency);
        Account merchant = upsert(AccountType.MERCHANT, msg.sellerWalletAccountId(), currency);
        Account pspClearing = upsert(AccountType.PSP_CLEARING, null, currency);

        String txnType = msg.type() == PaymentType.PAY_OUT ? "PAY_OUT_SETTLEMENT" : "PAY_IN_SETTLEMENT";
        JournalEntry entry = entries.save(JournalEntry.create(msg.paymentId(),
                txnType,
                "orderId=" + msg.orderId() + " psp=" + msg.pspReference()));

        BigDecimal amount = msg.amount();
        if (msg.type() == PaymentType.PAY_IN) {
            // Customer paid → credit Merchant; debit Customer (in our books)
            // Two-leg: Customer→PSP_Clearing→Merchant (compressed to single entry here)
            lines.save(JournalLine.debit(entry.getEntryId(), customer.getAccountId(), amount, currency));
            lines.save(JournalLine.credit(entry.getEntryId(), merchant.getAccountId(), amount, currency));
        } else {
            // PAY_OUT: debit Merchant, credit PSP_Clearing
            lines.save(JournalLine.debit(entry.getEntryId(), merchant.getAccountId(), amount, currency));
            lines.save(JournalLine.credit(entry.getEntryId(), pspClearing.getAccountId(), amount, currency));
        }
        ledgerEntriesCounter.increment();
        return entry;
    }

    @Transactional
    public Account upsert(AccountType type, UUID ownerRefId, String currency) {
        return accounts.findByAccountTypeAndOwnerRefIdAndCurrency(type, ownerRefId, currency)
                .orElseGet(() -> accounts.save(Account.create(type, ownerRefId, currency)));
    }

    @Transactional(readOnly = true)
    public List<JournalEntry> findEntriesByPaymentId(UUID paymentId) {
        return entries.findByTxnRef(paymentId);
    }

    @Transactional(readOnly = true)
    public List<JournalLine> findLinesByEntryId(UUID entryId) {
        return lines.findByEntryId(entryId);
    }

    @Transactional(readOnly = true)
    public BigDecimal balance(UUID accountId) {
        return lines.computeBalance(accountId);
    }
}
