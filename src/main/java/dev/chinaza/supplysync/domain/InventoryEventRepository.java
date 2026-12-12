package dev.chinaza.supplysync.domain;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;

public interface InventoryEventRepository extends JpaRepository<InventoryEvent, Long> {

    List<InventoryEvent> findByTenantIdAndRegionAndOccurredAtAfterOrderByOccurredAtAsc(
            String tenantId, String region, Instant since);

    List<InventoryEvent> findByTenantIdAndRegionOrderByOccurredAtAsc(String tenantId, String region);
}
