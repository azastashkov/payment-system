package com.payments.paymentservice.repository;

import com.payments.paymentservice.domain.OutboxRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface OutboxRepository extends JpaRepository<OutboxRecord, Long> {

    @Query(value = "SELECT * FROM outbox WHERE published_at IS NULL ORDER BY created_at ASC LIMIT :limit FOR UPDATE SKIP LOCKED",
            nativeQuery = true)
    List<OutboxRecord> findUnpublishedForUpdate(int limit);
}
