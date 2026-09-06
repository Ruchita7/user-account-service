package org.example.banking.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/**
 * One row per idempotency key that has already been applied to an account
 * (a debit/credit). A repeated request carrying the same key is a no-op — the
 * caller (transaction-service compensation / retry) gets the current balance back
 * instead of the operation being applied twice.
 */
@Entity
@Table(name = "processed_request")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ProcessedRequest {

    @Id
    @Column(name = "idempotency_key", nullable = false, updatable = false)
    private String idempotencyKey;

    @Column(name = "processed_at", nullable = false)
    private Instant processedAt;
}
