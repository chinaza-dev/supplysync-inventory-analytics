package dev.chinaza.supplysync.domain;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "inventory_events",
       indexes = @Index(name = "idx_events_tenant_region_sku_time",
                        columnList = "tenantId, region, sku, occurredAt"))
public class InventoryEvent {

    public enum Type { RECEIPT, SHIPMENT, ADJUSTMENT }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false) private String tenantId;
    @Column(nullable = false) private String sku;
    @Column(nullable = false) private String region;
    @Enumerated(EnumType.STRING) @Column(nullable = false) private Type type;
    @Column(nullable = false) private int quantity;
    @Column(nullable = false) private Instant occurredAt;

    protected InventoryEvent() { }

    public InventoryEvent(String tenantId, String sku, String region, Type type, int quantity, Instant occurredAt) {
        this.tenantId = tenantId;
        this.sku = sku;
        this.region = region;
        this.type = type;
        this.quantity = quantity;
        this.occurredAt = occurredAt;
    }

    /** Signed effect of this event on stock on hand. */
    public int stockDelta() {
        return switch (type) {
            case RECEIPT -> quantity;
            case SHIPMENT -> -quantity;
            case ADJUSTMENT -> quantity; // adjustments are already signed
        };
    }

    public Long getId() { return id; }
    public String getTenantId() { return tenantId; }
    public String getSku() { return sku; }
    public String getRegion() { return region; }
    public Type getType() { return type; }
    public int getQuantity() { return quantity; }
    public Instant getOccurredAt() { return occurredAt; }
}
