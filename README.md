# Inventory Reservation Lab

Inventory Reservation Lab is a full-stack project focused on stock consistency during order processing. Its core scenario is two customers trying to buy the last unit of a product. Exactly one order should reserve it, and a failed payment should make the unit available again.

## Current status

The Spring Boot backend exposes a health endpoint, and the React frontend displays the backend connection status. The order API, inventory reservations, and payment flow are planned.

## Repository layout

| Directory | Stack | Responsibility |
| --- | --- | --- |
| [`backend/`](backend/) | Java 21, Spring Boot, Maven | HTTP server and health endpoint |
| [`frontend/`](frontend/) | React, TypeScript, Vite | Web UI and local development proxy |

During local development, the browser requests `/actuator/health` from Vite on port `5173`. Vite forwards the request to Spring Boot on port `8080`.

## Run locally

The project has been verified with Java 21, Maven 3.9, and Node.js 24. Run the backend and frontend in separate terminals from the repository root.

**Backend**

```sh
cd backend
mvn spring-boot:run
```

The [health endpoint](http://127.0.0.1:8080/actuator/health) should return a JSON response with `"status": "UP"`.

**Frontend**

```sh
cd frontend
npm ci
npm run dev
```

In Windows PowerShell, `npm.cmd` can be used for both npm commands. Open the [web UI](http://127.0.0.1:5173/) to check the backend connection status.

## Roadmap

- **Orders and inventory.** Store orders, order items, and inventory in PostgreSQL. Create orders and reserve stock in one transaction. Use a conditional stock update to prevent overselling and verify it with concurrent requests.
- **Asynchronous processing.** Publish order events to Kafka through a transactional outbox. Make consumers idempotent and release reservations when simulated payments fail.
- **Status updates and verification.** Stream order status changes to the browser with server-sent events. Add Redis caching for selected reads, operational metrics, and integration tests for concurrency and failure recovery.
