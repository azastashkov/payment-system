package com.payments.pspmock.api;

import com.payments.pspmock.service.PspMockService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/psp")
public class PspController {

    private final PspMockService service;

    public PspController(PspMockService service) {
        this.service = service;
    }

    @PostMapping("/charge")
    public ResponseEntity<PspChargeResponse> charge(@Valid @RequestBody PspChargeRequest request) {
        PspChargeResponse response = service.process("CHARGE", request);
        return statusFor(response);
    }

    @PostMapping("/payout")
    public ResponseEntity<PspChargeResponse> payout(@Valid @RequestBody PspChargeRequest request) {
        PspChargeResponse response = service.process("PAYOUT", request);
        return statusFor(response);
    }

    @GetMapping("/transactions/{pspRefId}")
    public ResponseEntity<PspTransactionView> getTransaction(@PathVariable UUID pspRefId) {
        return ResponseEntity.ok(PspTransactionView.from(service.findByPspRefId(pspRefId)));
    }

    @GetMapping("/admin/transactions")
    public ResponseEntity<List<PspTransactionView>> listSince(@RequestParam Instant since) {
        return ResponseEntity.ok(service.listSince(since).stream().map(PspTransactionView::from).toList());
    }

    @ExceptionHandler(PspMockService.SimulatedTimeoutException.class)
    public ResponseEntity<String> handleTimeout(PspMockService.SimulatedTimeoutException e) {
        return ResponseEntity.status(HttpStatus.GATEWAY_TIMEOUT).body(e.getMessage());
    }

    @ExceptionHandler(PspMockService.TransactionNotFoundException.class)
    public ResponseEntity<String> handleNotFound(PspMockService.TransactionNotFoundException e) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(e.getMessage());
    }

    private static ResponseEntity<PspChargeResponse> statusFor(PspChargeResponse r) {
        return switch (r.status()) {
            case SUCCESS -> ResponseEntity.ok(r);
            case FAILED -> ResponseEntity.status(HttpStatus.PAYMENT_REQUIRED).body(r);
            case PENDING, UNKNOWN -> ResponseEntity.accepted().body(r);
        };
    }
}
