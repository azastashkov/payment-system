package com.payments.ledger.api;

import com.payments.ledger.domain.JournalEntry;
import com.payments.ledger.domain.JournalLine;
import com.payments.ledger.service.LedgerService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/ledger")
public class LedgerController {

    private final LedgerService service;

    public LedgerController(LedgerService service) {
        this.service = service;
    }

    @GetMapping("/entries")
    public ResponseEntity<List<Map<String, Object>>> getEntries(@RequestParam("paymentId") UUID paymentId) {
        List<JournalEntry> entries = service.findEntriesByPaymentId(paymentId);
        return ResponseEntity.ok(entries.stream().<Map<String, Object>>map(e -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("entryId", e.getEntryId());
            m.put("txnRef", e.getTxnRef());
            m.put("txnType", e.getTxnType());
            m.put("description", e.getDescription());
            m.put("createdAt", e.getCreatedAt());
            List<JournalLine> lines = service.findLinesByEntryId(e.getEntryId());
            m.put("lines", lines.stream().<Map<String, Object>>map(l -> {
                Map<String, Object> lm = new LinkedHashMap<>();
                lm.put("accountId", l.getAccountId());
                lm.put("debit", l.getDebit());
                lm.put("credit", l.getCredit());
                lm.put("currency", l.getCurrency());
                return lm;
            }).toList());
            return m;
        }).toList());
    }

    @GetMapping("/accounts/{accountId}/balance")
    public ResponseEntity<Map<String, Object>> balance(@PathVariable UUID accountId) {
        BigDecimal balance = service.balance(accountId);
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("accountId", accountId);
        body.put("balance", balance);
        return ResponseEntity.ok(body);
    }
}
