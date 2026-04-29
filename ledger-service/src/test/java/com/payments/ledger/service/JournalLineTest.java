package com.payments.ledger.service;

import com.payments.ledger.domain.JournalLine;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JournalLineTest {

    @Test
    void debitLineHasZeroCredit() {
        JournalLine line = JournalLine.debit(UUID.randomUUID(), UUID.randomUUID(),
                new BigDecimal("100.00"), "USD");
        assertThat(line.getDebit()).isEqualByComparingTo("100.00");
        assertThat(line.getCredit()).isEqualByComparingTo("0");
    }

    @Test
    void creditLineHasZeroDebit() {
        JournalLine line = JournalLine.credit(UUID.randomUUID(), UUID.randomUUID(),
                new BigDecimal("100.00"), "USD");
        assertThat(line.getCredit()).isEqualByComparingTo("100.00");
        assertThat(line.getDebit()).isEqualByComparingTo("0");
    }

    @Test
    void rejectsNegativeAmount() {
        assertThatThrownBy(() -> JournalLine.debit(UUID.randomUUID(), UUID.randomUUID(),
                new BigDecimal("-1.00"), "USD"))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
