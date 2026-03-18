package com.example.inventory.service;

import com.example.inventory.dao.InMemoryDatabase;
import com.example.inventory.model.Product;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

public class InventoryConcurrencyTest {
    public static void main(String[] args) throws Exception {
        shouldKeepInboundUpdatesAtomicPerProduct();
        shouldRejectNonPositiveMovementQuantities();
        shouldRejectNegativeAdjustmentTarget();
        shouldEnforceSkuUniquenessAtomically();
        System.out.println("All inventory concurrency checks passed.");
    }

    private static void shouldKeepInboundUpdatesAtomicPerProduct() throws Exception {
        InMemoryDatabase db = new InMemoryDatabase();
        InventoryService inventoryService = new InventoryService(db, new OperationLogService(db));
        Product product = db.saveProduct("SKU-ATOMIC", "Atomic", "", 1.0, 5);

        int operations = 100;
        List<Future<Void>> futures = runConcurrently(operations, () -> {
            inventoryService.inbound(Map.of("productId", String.valueOf(product.id()), "quantity", "1", "reason", "restock"), "keeper");
            return null;
        });
        for (Future<Void> future : futures) {
            future.get();
        }

        int finalQuantity = db.inventoryOf(product.id());
        if (finalQuantity != operations) {
            throw new AssertionError("Expected final quantity " + operations + " but was " + finalQuantity);
        }
    }

    private static void shouldRejectNonPositiveMovementQuantities() {
        InMemoryDatabase db = new InMemoryDatabase();
        InventoryService inventoryService = new InventoryService(db, new OperationLogService(db));
        Product product = db.saveProduct("SKU-QTY", "Qty", "", 1.0, 5);

        assertThrows(() -> inventoryService.inbound(Map.of("productId", String.valueOf(product.id()), "quantity", "0", "reason", "restock"), "keeper"), "数量必须大于 0");
        assertThrows(() -> inventoryService.outbound(Map.of("productId", String.valueOf(product.id()), "quantity", "-5", "reason", "ship"), "keeper"), "数量必须大于 0");
    }

    private static void shouldRejectNegativeAdjustmentTarget() {
        InMemoryDatabase db = new InMemoryDatabase();
        InventoryService inventoryService = new InventoryService(db, new OperationLogService(db));
        Product product = db.saveProduct("SKU-ADJUST", "Adjust", "", 1.0, 5);

        assertThrows(() -> inventoryService.adjust(Map.of("productId", String.valueOf(product.id()), "targetQuantity", "-3", "reason", "count"), "keeper"), "目标库存不能小于 0");
    }

    private static void shouldEnforceSkuUniquenessAtomically() throws Exception {
        InMemoryDatabase db = new InMemoryDatabase();
        ProductService productService = new ProductService(db, new OperationLogService(db));

        int attempts = 20;
        List<Future<Void>> futures = runConcurrently(attempts, () -> {
            try {
                productService.create(Map.of("sku", "DUPLICATE-SKU", "name", "Widget", "description", "", "unitPrice", "1.5", "alertThreshold", "2"), "admin");
            } catch (IllegalArgumentException expected) {
                if (!"SKU 已存在".equals(expected.getMessage())) {
                    throw expected;
                }
            }
            return null;
        });

        for (Future<Void> future : futures) {
            future.get();
        }

        long duplicateCount = db.products().stream().filter(product -> "DUPLICATE-SKU".equals(product.sku())).count();
        if (duplicateCount != 1) {
            throw new AssertionError("Expected exactly one product for DUPLICATE-SKU but found " + duplicateCount);
        }
    }

    private static <T> List<Future<T>> runConcurrently(int tasks, Callable<T> callable) throws Exception {
        ExecutorService executor = Executors.newFixedThreadPool(tasks);
        CountDownLatch ready = new CountDownLatch(tasks);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<T>> futures = java.util.stream.IntStream.range(0, tasks)
                .mapToObj(i -> executor.submit(() -> {
                    ready.countDown();
                    start.await();
                    return callable.call();
                }))
                .toList();
        ready.await();
        start.countDown();
        executor.shutdown();
        return futures;
    }

    private static void assertThrows(ThrowingRunnable runnable, String expectedMessage) {
        try {
            runnable.run();
            throw new AssertionError("Expected IllegalArgumentException with message: " + expectedMessage);
        } catch (IllegalArgumentException ex) {
            if (!expectedMessage.equals(ex.getMessage())) {
                throw new AssertionError("Expected message '" + expectedMessage + "' but was '" + ex.getMessage() + "'");
            }
        } catch (Exception ex) {
            throw new AssertionError("Unexpected exception type", ex);
        }
    }

    @FunctionalInterface
    private interface ThrowingRunnable {
        void run() throws Exception;
    }
}
