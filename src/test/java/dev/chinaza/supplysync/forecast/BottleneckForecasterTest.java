package dev.chinaza.supplysync.forecast;

import dev.chinaza.supplysync.domain.InventoryEvent;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

import static dev.chinaza.supplysync.domain.InventoryEvent.Type.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class BottleneckForecasterTest {

    private static final Instant NOW = Instant.parse("2025-03-29T00:00:00Z");
    private static final Instant WINDOW_START = NOW.minus(28, ChronoUnit.DAYS);

    private static InventoryEvent event(String sku, InventoryEvent.Type type, int qty, int daysAgo) {
        return new InventoryEvent("acme", sku, "ON", type, qty, NOW.minus(daysAgo, ChronoUnit.DAYS));
    }

    @Test
    void flagsSkuWithLowDaysOfCover() {
        var events = List.of(
                event("SKU-1", RECEIPT, 300, 40),
                event("SKU-1", SHIPMENT, 140, 20),
                event("SKU-1", SHIPMENT, 140, 5));   // 280 shipped in 28 days = 10/day, 20 on hand

        var result = new BottleneckForecaster(7).detect(events, WINDOW_START, NOW);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).sku()).isEqualTo("SKU-1");
        assertThat(result.get(0).dailyDemand()).isEqualTo(10.0);
        assertThat(result.get(0).daysOfCover()).isEqualTo(2.0);
    }

    @Test
    void ignoresHealthyAndIdleSkus() {
        var events = List.of(
                event("SKU-2", RECEIPT, 1000, 30),
                event("SKU-2", SHIPMENT, 28, 3),     // 1/day, 972 on hand
                event("SKU-3", RECEIPT, 5, 10));     // no demand

        assertThat(new BottleneckForecaster(7).detect(events, WINDOW_START, NOW)).isEmpty();
    }

    @Test
    void ordersByMostUrgentFirst() {
        var events = List.of(
                event("SKU-A", RECEIPT, 50, 30), event("SKU-A", SHIPMENT, 28, 1),
                event("SKU-B", RECEIPT, 10, 30), event("SKU-B", SHIPMENT, 28, 1));

        var result = new BottleneckForecaster(30).detect(events, WINDOW_START, NOW);

        assertThat(result).extracting(BottleneckForecaster.Bottleneck::sku).containsExactly("SKU-B", "SKU-A");
    }

    @Test
    void rejectsNonPositiveThreshold() {
        assertThatThrownBy(() -> new BottleneckForecaster(0)).isInstanceOf(IllegalArgumentException.class);
    }
}
