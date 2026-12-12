package dev.chinaza.supplysync.api;

import dev.chinaza.supplysync.domain.InventoryEvent;
import dev.chinaza.supplysync.domain.InventoryEventRepository;
import dev.chinaza.supplysync.forecast.BottleneckForecaster;
import dev.chinaza.supplysync.forecast.BottleneckForecaster.Bottleneck;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping("/api/v1/tenants/{tenantId}")
public class InventoryController {

    public record EventRequest(
            @NotBlank String sku,
            @NotBlank @Size(max = 8) String region,
            @NotNull InventoryEvent.Type type,
            @NotNull Integer quantity,
            @NotNull Instant occurredAt) { }

    private final InventoryEventRepository repository;
    private final BottleneckForecaster forecaster;
    private final Duration demandWindow;

    public InventoryController(InventoryEventRepository repository,
                               @Value("${supplysync.min-days-of-cover:7}") double minDaysOfCover,
                               @Value("${supplysync.demand-window-days:28}") long windowDays) {
        this.repository = repository;
        this.forecaster = new BottleneckForecaster(minDaysOfCover);
        this.demandWindow = Duration.ofDays(windowDays);
    }

    @PostMapping("/events")
    @ResponseStatus(HttpStatus.ACCEPTED)
    @CacheEvict(cacheNames = "bottlenecks", key = "#tenantId + ':' + #request.region()")
    public void ingest(@PathVariable String tenantId, @Valid @RequestBody EventRequest request) {
        repository.save(new InventoryEvent(tenantId, request.sku(), request.region(),
                request.type(), request.quantity(), request.occurredAt()));
    }

    @GetMapping("/bottlenecks")
    @Cacheable(cacheNames = "bottlenecks", key = "#tenantId + ':' + #region")
    public List<Bottleneck> bottlenecks(@PathVariable String tenantId, @RequestParam String region) {
        Instant now = Instant.now();
        var events = repository.findByTenantIdAndRegionOrderByOccurredAtAsc(tenantId, region);
        return forecaster.detect(events, now.minus(demandWindow), now);
    }
}
