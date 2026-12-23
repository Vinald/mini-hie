package ug.minihie.sync;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface SyncOperationLedgerRepository extends JpaRepository<SyncOperationLedger, UUID> {

    Optional<SyncOperationLedger> findByIdempotencyKey(String idempotencyKey);
}
