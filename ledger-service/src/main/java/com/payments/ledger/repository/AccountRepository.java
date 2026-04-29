package com.payments.ledger.repository;

import com.payments.ledger.domain.Account;
import com.payments.ledger.domain.AccountType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface AccountRepository extends JpaRepository<Account, UUID> {

    Optional<Account> findByAccountTypeAndOwnerRefIdAndCurrency(AccountType type, UUID ownerRefId, String currency);
}
