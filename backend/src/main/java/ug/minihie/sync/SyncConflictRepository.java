package ug.minihie.sync;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface SyncConflictRepository extends JpaRepository<SyncConflict, UUID> {

    List<SyncConflict> findByStatus(SyncConflictStatus status);
}
