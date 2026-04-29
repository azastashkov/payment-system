package com.payments.wallet.repository;

import com.payments.wallet.domain.UserPaymentTotal;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserPaymentTotalRepository extends JpaRepository<UserPaymentTotal, UserPaymentTotal.Pk> {
}
