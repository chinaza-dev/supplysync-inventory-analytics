package dev.chinaza.supplysync.forecast;

import dev.chinaza.supplysync.domain.InventoryEvent;

import java.time.Duration;
import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Estimates days of stock cover per SKU from inventory events
 * and flags SKUs whose cover falls below a threshold.
 */
public class BottleneckForecaster {

    public record Bottleneck(String sku, String region, int onHand, double dailyDemand, double daysOfCover) { }

    private final double minDaysOfCover;

    public BottleneckForecaster(double minDaysOfCover) {
        if (minDaysOfCover <= 0) throw new IllegalArgumentException("minDaysOfCover must be positive");
        this.minDaysOfCover = minDaysOfCover;
    }

    /**
     * @param allEvents   full event history for one tenant and region (used for stock on hand)
     * @param windowStart start of the demand window
     * @param now         end of the demand window
     */
    public List<Bottleneck> detect(List<InventoryEvent> allEvents, Instant windowStart, Instant now) {
        double windowDays = Math.max(1.0, Duration.between(windowStart, now).toHours() / 24.0);

        Map<String, List<InventoryEvent>> bySku = allEvents.stream()
                .collect(Collectors.groupingBy(InventoryEvent::getSku));

        List<Bottleneck> result = new ArrayList<>();
        for (var entry : bySku.entrySet()) {
            List<InventoryEvent> events = entry.getValue();
            int onHand = events.stream().mapToInt(InventoryEvent::stockDelta).sum();
            int shipped = events.stream()
                    .filter(e -> e.getType() == InventoryEvent.Type.SHIPMENT)
                    .filter(e -> !e.getOccurredAt().isBefore(windowStart))
                    .mapToInt(InventoryEvent::getQuantity)
                    .sum();
            double dailyDemand = shipped / windowDays;
            if (dailyDemand == 0) continue; // no demand, no bottleneck

            double cover = Math.max(0, onHand) / dailyDemand;
            if (cover < minDaysOfCover) {
                String region = events.get(0).getRegion();
                result.add(new Bottleneck(entry.getKey(), region, onHand, round(dailyDemand), round(cover)));
            }
        }
        result.sort(Comparator.comparingDouble(Bottleneck::daysOfCover));
        return result;
    }

    private static double round(double v) {
        return Math.round(v * 100.0) / 100.0;
    }
}
