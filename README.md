# Inventory Reservation Lab

Inventory Reservation Lab is a full-stack project focused on stock consistency during order processing. Its core scenario is two customers trying to buy the last unit of a product. Exactly one order should reserve it, and a failed payment should make the unit available again.

## Current status

The Spring Boot API creates an order, writes its item, and reserves stock in one PostgreSQL transaction. A conditional stock update only succeeds when enough units are available. PostgreSQL integration tests cover inventory reservations, successful order creation, and rollback when writing the order item fails.

The React frontend displays backend health and lets users browse inventory, create orders, and look them up by ID.

## Repository layout

| Directory | Stack | Responsibility |
| --- | --- | --- |
| [`backend/`](backend/) | Java 21, Spring Boot, Maven | Order API, inventory reservations, and integration tests |
| [`frontend/`](frontend/) | React, TypeScript, Vite | Web UI and local development proxy |
| [`db/`](db/) | PostgreSQL | Schema for inventory, orders, and order items |

During local development, Vite on port `5173` forwards requests for `/actuator/health` and `/api` to Spring Boot on port `8080`.

## Run locally

Use Java 21, Maven 3.9, Node.js 24, and PostgreSQL 17. The examples below use PowerShell from the repository root.

**Database**

Start a local PostgreSQL instance with Docker. Replace `local_dev_password` with a password for your local container.

```powershell
$env:POSTGRES_PASSWORD = 'local_dev_password'
docker run -d --name orderflow-db -e POSTGRES_USER=orderflow -e POSTGRES_DB=orderflow -e POSTGRES_PASSWORD -p 127.0.0.1:5432:5432 -v orderflow-pgdata:/var/lib/postgresql/data postgres:17
docker exec orderflow-db pg_isready -h 127.0.0.1 -U orderflow -d orderflow
```

Once PostgreSQL reports `accepting connections`, apply the schema once to the new database.

```powershell
Get-Content -Raw .\db\schema.sql | docker exec -i orderflow-db psql -U orderflow -d orderflow -v ON_ERROR_STOP=1 --single-transaction -f -
```

If you already have this container, reuse it and start it with `docker start orderflow-db` when it is stopped.

**Backend**

In the terminal where you set `POSTGRES_PASSWORD`, configure the backend to connect to PostgreSQL.

```powershell
$env:SPRING_DATASOURCE_URL = 'jdbc:postgresql://127.0.0.1:5432/orderflow'
$env:SPRING_DATASOURCE_USERNAME = 'orderflow'
$env:SPRING_DATASOURCE_PASSWORD = $env:POSTGRES_PASSWORD
mvn -f backend/pom.xml spring-boot:run
```

Set `SPRING_DATASOURCE_PASSWORD` to the existing container's password if reusing a database. The [health endpoint](http://127.0.0.1:8080/actuator/health) should return a JSON response with `"status": "UP"`.

**Frontend**

In a separate terminal, run the following commands from the repository root.

```powershell
cd frontend
npm.cmd ci
npm.cmd run dev
```

Add a sample SKU to a new database before trying the order form.

```powershell
docker exec orderflow-db psql -U orderflow -d orderflow -c "INSERT INTO inventory (sku, available_quantity) VALUES ('DEMO-KB-001', 5) ON CONFLICT (sku) DO NOTHING;"
```

Open the [web UI](http://127.0.0.1:5173/) and click **Refresh inventory** to see all SKUs and their available quantities. Enter `DEMO-KB-001` and a quantity, then click **Create order**. A successful submission shows the new order ID and fills in the lookup field. Click **Look up order** to see the order status. If the requested stock is unavailable, the form displays a stock error.

## Inventory API

`GET /api/inventory` returns a JSON array sorted by SKU. Each item contains `sku` and `availableQuantity`. Out-of-stock items appear with a quantity of zero.

## Order API

`POST /api/orders` accepts a non-blank `sku` and a positive integer `quantity`. With the sample SKU from the local setup and the backend running, submit an order from PowerShell.

```powershell
$body = @{ sku = 'DEMO-KB-001'; quantity = 2 } | ConvertTo-Json
$body | curl.exe -i -H 'Content-Type: application/json' --data-binary '@-' http://127.0.0.1:8080/api/orders
```

| Status | Result |
| --- | --- |
| `201 Created` | The order is reserved. The response contains its ID, for example `{"orderId": 1}`. |
| `400 Bad Request` | The request is invalid, for example when the SKU is blank or the quantity is missing or zero. |
| `409 Conflict` | The requested stock could not be reserved. The response includes an error message. |

Successful requests consume stock, so repeated requests can eventually return `409`.

`GET /api/orders/{orderId}` returns the current status of an order. Use the ID returned by the create request in place of `1` in this example.

```powershell
curl.exe -i http://127.0.0.1:8080/api/orders/1
```

| Status | Result |
| --- | --- |
| `200 OK` | The response contains the order ID and status, for example `{"orderId": 1, "status": "RESERVED"}`. |
| `404 Not Found` | No order exists with that ID. The response body is empty. |

## Integration tests

With PostgreSQL running and the schema applied, run the tests from the repository root in a terminal with the same `SPRING_DATASOURCE_*` variables. The tests roll back or clean up their fixture data.

The concurrency test starts two order attempts for the last unit of a SKU. It verifies that exactly one succeeds, one order item is recorded, and available stock reaches zero. Order status tests cover an existing order and an unknown ID.

```powershell
mvn -f backend/pom.xml test
```

## Roadmap

- **Asynchronous processing.** Publish order events to Kafka through a transactional outbox. Make consumers idempotent and release reservations when simulated payments fail.
- **Status updates and monitoring.** Stream order status changes to the browser with server-sent events. Add Redis caching for selected reads, operational metrics, and failure recovery tests.
