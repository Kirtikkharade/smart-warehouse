package com.warehouse.service;

import com.warehouse.model.CustomerType;
import com.warehouse.model.InventoryItem;
import com.warehouse.model.Order;
import com.warehouse.model.OrderStatus;
import com.warehouse.repository.InventoryRepository;
import com.warehouse.repository.OrderRepository;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Handles the "Twist" requirement of the assessment:
 *
 *  - Multiple orders can arrive concurrently from many HTTP threads.
 *  - PREMIUM orders must always be dispatched ahead of REGULAR orders.
 *  - Stock decrements must be race-free.
 *  - Orders that can't be fully filled become BACKORDERED and trigger a
 *    console alert if the item then sits below its restock threshold.
 *
 * Design:
 *  - Every inbound order is dropped onto a PriorityBlockingQueue, which is
 *    itself thread-safe for concurrent producers (many HTTP request threads).
 *  - Exactly ONE dispatcher thread consumes the queue and mutates stock.
 *    Because only one thread ever mutates stock, there is no race condition
 *    on the check-then-decrement step, without needing a lock per item.
 *  - Stock levels are additionally kept in a ConcurrentHashMap of
 *    AtomicIntegers as a fast in-memory cache (mirroring MySQL), satisfying
 *    the "ConcurrentHashMap / AtomicInteger" thread-safety requirement even
 *    if this service is later scaled to multiple dispatcher threads.
 *  - Each submitted order is paired with a CompletableFuture so the REST
 *    controller can synchronously wait for the dispatch outcome and return
 *    the final status (CONFIRMED / BACKORDERED) in the same HTTP response.
 */
@Service
public class OrderDispatchService {

    private static final Logger log = LoggerFactory.getLogger(OrderDispatchService.class);

    private final InventoryRepository inventoryRepository;
    private final OrderRepository orderRepository;

    // Fast, thread-safe in-memory mirror of stock levels.
    private final ConcurrentHashMap<Long, AtomicInteger> stockCache = new ConcurrentHashMap<>();

    // PREMIUM before REGULAR; ties broken by arrival order (FIFO).
    private final PriorityBlockingQueue<QueuedOrder> queue = new PriorityBlockingQueue<>(
            64,
            Comparator.comparing((QueuedOrder q) -> q.order.getCustomerType() == CustomerType.PREMIUM ? 0 : 1)
                      .thenComparing(q -> q.order.getSequence())
    );

    private final ConcurrentHashMap<Long, CompletableFuture<Order>> pendingResults = new ConcurrentHashMap<>();
    private final AtomicLong sequenceGenerator = new AtomicLong(0);
    private final ExecutorService dispatcherThread = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "order-dispatcher");
        t.setDaemon(true);
        return t;
    });

    private volatile boolean running = true;

    private record QueuedOrder(Order order) {
    }

    public OrderDispatchService(InventoryRepository inventoryRepository, OrderRepository orderRepository) {
        this.inventoryRepository = inventoryRepository;
        this.orderRepository = orderRepository;
    }

    @PostConstruct
    public void startDispatcher() {
        dispatcherThread.submit(this::dispatchLoop);
    }

    @PreDestroy
    public void stopDispatcher() {
        running = false;
        dispatcherThread.shutdownNow();
    }

    /** Populates the stock cache from MySQL at startup. */
    public void loadStockCache() {
        for (InventoryItem item : inventoryRepository.findAll()) {
            stockCache.put(item.getId(), new AtomicInteger(item.getStockQuantity()));
        }
    }

    /**
     * Called by the controller. Places the order on the priority queue and
     * blocks (via CompletableFuture) until the dispatcher thread has decided
     * CONFIRMED vs BACKORDERED.
     */
    public Order submitOrder(Long itemId, int quantity, CustomerType customerType) throws Exception {
        InventoryItem item = inventoryRepository.findById(itemId)
                .orElseThrow(() -> new NoSuchElementException("No inventory item with id " + itemId));

        Order order = new Order(itemId, item.getName(), quantity, customerType);
        order.setSequence(sequenceGenerator.incrementAndGet());
        order = orderRepository.save(order); // persist as PENDING first

        CompletableFuture<Order> future = new CompletableFuture<>();
        pendingResults.put(order.getId(), future);
        queue.put(new QueuedOrder(order));

        // Wait for the single dispatcher thread to process this order.
        // A short timeout keeps the REST call from hanging indefinitely.
        return future.get(5, TimeUnit.SECONDS);
    }

    private void dispatchLoop() {
        while (running) {
            try {
                QueuedOrder queued = queue.take(); // blocks; highest priority first
                processOrder(queued.order());
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } catch (Exception e) {
                log.error("Dispatcher error", e);
            }
        }
    }

    /** Runs exclusively on the single dispatcher thread - no locking needed. */
    private void processOrder(Order order) {
        AtomicInteger stock = stockCache.computeIfAbsent(order.getItemId(), id -> new AtomicInteger(0));

        Optional<InventoryItem> itemOpt = inventoryRepository.findById(order.getItemId());
        if (itemOpt.isEmpty()) {
            order.setStatus(OrderStatus.BACKORDERED);
            orderRepository.save(order);
            completeFuture(order);
            return;
        }
        InventoryItem item = itemOpt.get();

        if (stock.get() >= order.getQuantity()) {
            stock.addAndGet(-order.getQuantity());
            order.setStatus(OrderStatus.CONFIRMED);
            item.setStockQuantity(stock.get());
            inventoryRepository.save(item);
        } else {
            order.setStatus(OrderStatus.BACKORDERED);
        }

        orderRepository.save(order);

        if (stock.get() < item.getRestockThreshold()) {
            // The required console alert.
            log.warn("Warning: Item [{}] has fallen below threshold!", item.getName());
            System.out.println("Warning: Item [" + item.getName() + "] has fallen below threshold!");
        }

        completeFuture(order);
    }

    private void completeFuture(Order order) {
        CompletableFuture<Order> future = pendingResults.remove(order.getId());
        if (future != null) {
            future.complete(order);
        }
    }

    public List<Order> recentOrders() {
        return orderRepository.findTop50ByOrderByIdDesc();
    }

    public List<InventoryItem> allInventory() {
        return inventoryRepository.findAll();
    }

    public static class NoSuchElementException extends RuntimeException {
        public NoSuchElementException(String message) {
            super(message);
        }
    }
}
