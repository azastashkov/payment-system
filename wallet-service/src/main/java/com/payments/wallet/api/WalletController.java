package com.payments.wallet.api;

import com.payments.wallet.domain.UserPaymentTotal;
import com.payments.wallet.domain.Wallet;
import com.payments.wallet.service.WalletService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/wallets")
public class WalletController {

    private final WalletService service;

    public WalletController(WalletService service) {
        this.service = service;
    }

    @GetMapping("/{merchantId}")
    public ResponseEntity<Map<String, Object>> getWallet(@PathVariable UUID merchantId,
                                                          @RequestParam(defaultValue = "USD") String currency) {
        Wallet w = service.findByMerchant(merchantId, currency);
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("walletId", w.getWalletId());
        body.put("merchantId", w.getMerchantId());
        body.put("currency", w.getCurrency());
        body.put("balance", w.getBalance());
        body.put("version", w.getVersion());
        return ResponseEntity.ok(body);
    }

    @GetMapping("/{merchantId}/users/{userId}")
    public ResponseEntity<Map<String, Object>> getUserTotal(@PathVariable UUID merchantId,
                                                              @PathVariable UUID userId,
                                                              @RequestParam(defaultValue = "USD") String currency) {
        UserPaymentTotal t = service.findUserTotal(userId, currency);
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("userId", userId);
        body.put("currency", currency);
        body.put("totalPaidAmount", t.getTotalPaidAmount());
        body.put("paymentCount", t.getPaymentCount());
        body.put("lastPaidAt", t.getLastPaidAt());
        return ResponseEntity.ok(body);
    }

    @ExceptionHandler(WalletService.WalletNotFoundException.class)
    public ResponseEntity<Map<String, String>> notFound(WalletService.WalletNotFoundException e) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", e.getMessage()));
    }
}
