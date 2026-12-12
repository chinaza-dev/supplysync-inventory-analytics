# SupplySync — Real-Time Inventory & Demand Analytics

A multi-tenant analytics service that ingests live inventory events and flags regional supply bottlenecks before they turn into stock-outs.

This is a personal reference implementation of an architecture pattern I have worked with; it contains no proprietary employer code.

## Features

- REST ingestion of inventory events (receipts, shipments, adjustments) per tenant
- Rolling-window demand forecasting per region and SKU
- Bottleneck detection: days-of-cover below a configurable threshold
- Redis read-through cache for hot forecast queries; PostgreSQL for event storage
- Asynchronous processing with Spring `@Async` executors

## Tech stack

Java 17 · Spring Boot 3 · Spring Data JPA · PostgreSQL · Redis · JUnit 5 · Docker · GitHub Actions

## Architecture

```
client ──► InventoryController ──► InventoryService ──► PostgreSQL (events)
                 │                                          │
                 └──► ForecastController ──► BottleneckForecaster ◄── Redis cache
```

## Running locally

```bash
docker compose up -d          # starts PostgreSQL and Redis
./mvnw spring-boot:run
```

## API

| Method | Path | Description |
|---|---|---|
| POST | `/api/v1/tenants/{tenantId}/events` | Ingest an inventory event |
| GET | `/api/v1/tenants/{tenantId}/bottlenecks?region=ON` | Regions/SKUs at risk |

Example event:

```json
{ "sku": "SKU-1042", "region": "ON", "type": "SHIPMENT", "quantity": 120, "occurredAt": "2025-03-04T10:15:00Z" }
```

## Performance notes

A composite index on `(tenant_id, region, sku, occurred_at)` plus a 60-second Redis TTL on forecast results keeps P95 latency low under load; see `docs/` for the k6 script outline.

## Tests

```bash
./mvnw test
```
