# Smart Warehouse — Inventory & Order Dispatcher

Full-stack solution for the "Smart Warehouse" assessment.

- **Backend:** Java 17, Spring Boot 3, Spring Data JPA, MySQL
- **Frontend:** React (Create React App), plain CSS

## How the "twist" is implemented

Multiple orders can hit `POST /api/orders` at the same time from different
HTTP threads. Correctness (PREMIUM-first, no lost/double stock decrements)
is handled like this:

1. Every incoming order is dropped onto a `PriorityBlockingQueue`
   (thread-safe for many concurrent producers), ordered by:
   **PREMIUM before REGULAR, then first-come-first-served.**
2. Exactly **one** dedicated dispatcher thread drains that queue and is the
   *only* thread that ever checks/decrements stock — so there's no race on
   "check stock, then decrement," without needing a per-item lock.
3. Stock is also mirrored in a `ConcurrentHashMap<Long, AtomicInteger>`
   (mirroring MySQL) as the fast-path source of truth, satisfying the
   thread-safety requirement even if more dispatcher threads are added later.
4. If stock can't cover the order, the order is marked `BACKORDERED` and,
   if the item is now below its restock threshold, the required console
   alert is printed: `Warning: Item [X] has fallen below threshold!`
5. The REST call waits (via `CompletableFuture`, 5s timeout) for the
   dispatcher's decision, so the frontend gets the final `CONFIRMED` /
   `BACKORDERED` status in the same HTTP response and can color the row
   accordingly.

## Running the backend

1. Start MySQL and create the schema (or let the app do it — the
   datasource URL uses `createDatabaseIfNotExist=true`):
   ```sql
   CREATE DATABASE smart_warehouse;
   ```
2. Edit `backend/src/main/resources/application.properties` with your
   MySQL username/password.
3. Run it:
   ```bash
   cd backend
   mvn spring-boot:run
   ```
   The API starts on `http://localhost:8080`. Three items are seeded
   automatically on first run:
   - Steel Bolts (M8) — 50 in stock / threshold 15
   - Hydraulic Pump Unit — 8 in stock / threshold 5
   - Warehouse Pallet Jack — 20 in stock / threshold 10

### API

| Method | Path            | Body                                                              |
|--------|-----------------|--------------------------------------------------------------------|
| GET    | `/api/inventory` | —                                                                  |
| GET    | `/api/orders`    | —  (most recent 50)                                                |
| POST   | `/api/orders`    | `{ "itemId": 1, "quantity": 3, "customerType": "PREMIUM" }`        |

## Running the frontend

```bash
cd frontend
npm install
npm start
```

Opens `http://localhost:3000` and talks to the API at
`http://localhost:8080` (see `src/api.js` if you need to change the host).

## Project layout

```
backend/
  src/main/java/com/warehouse/
    model/        InventoryItem, Order, CustomerType, OrderStatus
    dto/          OrderRequest
    repository/   InventoryRepository, OrderRepository (Spring Data JPA)
    service/      OrderDispatchService (priority queue + dispatcher thread),
                  DataSeeder (seeds 3 items)
    controller/   InventoryController, OrderController
frontend/
  src/
    App.js                     dashboard shell / data fetching
    components/InventoryTable  inventory list, low-stock highlighting
    components/OrderForm       new order form
    components/RecentOrders    recent orders, red row when BACKORDERED
```
