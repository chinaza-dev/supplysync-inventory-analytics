# SupplySync — Real-Time Inventory & Demand Analytics

A multi-tenant analytics service that ingests live inventory events and flags regional supply bottlenecks before they turn into stock-outs.

This is a personal reference implementation of an architecture pattern I have worked with; it contains no proprietary employer code.

## Features

- REST ingestion of inventory events (receipts, shipments, adjustments) per tenant
- Rolling-window demand forecasting per region and SKU
- Bottleneck detection: days of cover below a configurable threshold
- Redis cache for hot bottleneck queries, evicted on new events; PostgreSQL for event storage
- Composite index on `(tenantId, region, sku, occurredAt)` for fast windowed reads

## Tech stack

Java 17 · Spring Boot 3 · Spring Data JPA · PostgreSQL · Redis · JUnit 5 · Docker · GitHub Actions

## Project layout

```
src/main/java/dev/chinaza/supplysync
├── api/InventoryController.java        REST endpoints
├── domain/InventoryEvent.java          JPA entity
├── domain/InventoryEventRepository.java
└── forecast/BottleneckForecaster.java  days-of-cover logic
```

## Running locally

```bash
docker compose up -d      # PostgreSQL + Redis
mvn spring-boot:run
```

## API

| Method | Path | Description |
|---|---|---|
| POST | `/api/v1/tenants/{tenantId}/events` | Ingest an inventory event |
| GET | `/api/v1/tenants/{tenantId}/bottlenecks?region=ON` | SKUs at risk in a region, most urgent first |

Example event:

```json
{ "sku": "SKU-1042", "region": "ON", "type": "SHIPMENT", "quantity": 120, "occurredAt": "2025-03-04T10:15:00Z" }
```

## How the forecast works

For each SKU: stock on hand is the signed sum of all events, daily demand is shipments in the last 28 days divided by 28, and days of cover is on hand divided by daily demand. SKUs below 7 days of cover (configurable in `application.yml`) are returned.

## Tests

```bash
mvn test
```
