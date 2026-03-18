package com.example.inventory.dao;

import com.example.inventory.model.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicLong;

public class InMemoryDatabase {
    private final AtomicLong productSeq = new AtomicLong(0);
    private final AtomicLong movementSeq = new AtomicLong(0);
    private final AtomicLong logSeq = new AtomicLong(0);

    private final Map<Long, User> users = new ConcurrentHashMap<>();
    private final Map<Long, Product> products = new ConcurrentHashMap<>();
    private final Map<Long, Integer> inventory = new ConcurrentHashMap<>();
    private final Map<Long, Object> inventoryLocks = new ConcurrentHashMap<>();
    private final List<StockMovement> movements = new CopyOnWriteArrayList<>();
    private final List<OperationLog> logs = new CopyOnWriteArrayList<>();

    public InMemoryDatabase() {
        users.put(1L, new User(1, "admin", "Admin123!", "系统管理员", EnumSet.of(RoleType.ADMIN)));
        users.put(2L, new User(2, "keeper", "Keeper123!", "仓库管理员", EnumSet.of(RoleType.WAREHOUSE)));
        users.put(3L, new User(3, "finance", "Finance123!", "财务专员", EnumSet.of(RoleType.FINANCE)));
    }

    public Collection<User> users() { return users.values(); }
    public Optional<User> userByUsername(String username) { return users.values().stream().filter(u -> u.username().equals(username)).findFirst(); }
    public User saveUser(User user) { users.put(user.id(), user); return user; }

    public synchronized Product saveProduct(String sku, String name, String description, double unitPrice, int threshold) {
        productBySku(sku).ifPresent(existing -> { throw new IllegalArgumentException("SKU 已存在"); });
        long id = productSeq.incrementAndGet();
        Product product = new Product(id, sku, name, description, unitPrice, threshold);
        products.put(id, product);
        inventory.put(id, 0);
        inventoryLocks.put(id, new Object());
        return product;
    }

    public Collection<Product> products() { return products.values(); }
    public Optional<Product> productById(long id) { return Optional.ofNullable(products.get(id)); }
    public Optional<Product> productBySku(String sku) { return products.values().stream().filter(p -> p.sku().equalsIgnoreCase(sku)).findFirst(); }
    public int inventoryOf(long productId) { return inventory.getOrDefault(productId, 0); }
    public synchronized void setInventory(long productId, int quantity) { inventory.put(productId, quantity); }
    public Map<Long, Integer> inventorySnapshot() { return Map.copyOf(inventory); }

    public StockMovement applyInventoryMovement(long productId, MovementType type, int qty, String operator, String reason) {
        synchronized (inventoryLock(productId)) {
            int beforeQty = inventory.getOrDefault(productId, 0);
            int afterQty = type == MovementType.INBOUND ? beforeQty + qty : beforeQty - qty;
            if (afterQty < 0) throw new IllegalArgumentException("库存不足");
            inventory.put(productId, afterQty);
            return saveMovement(productId, type, qty, beforeQty, afterQty, operator, reason);
        }
    }

    public StockMovement adjustInventory(long productId, int targetQty, String operator, String reason) {
        synchronized (inventoryLock(productId)) {
            int beforeQty = inventory.getOrDefault(productId, 0);
            inventory.put(productId, targetQty);
            return saveMovement(productId, MovementType.ADJUSTMENT, Math.abs(targetQty - beforeQty), beforeQty, targetQty, operator, reason);
        }
    }

    public synchronized StockMovement saveMovement(long productId, MovementType type, int qty, int beforeQty, int afterQty, String operator, String reason) {
        StockMovement movement = new StockMovement(movementSeq.incrementAndGet(), productId, type, qty, beforeQty, afterQty, operator, reason, java.time.LocalDateTime.now());
        movements.add(0, movement);
        return movement;
    }

    public List<StockMovement> movements() { return List.copyOf(movements); }

    public synchronized OperationLog saveLog(String username, String action, String detail) {
        OperationLog log = new OperationLog(logSeq.incrementAndGet(), username, java.time.LocalDateTime.now(), action, detail);
        logs.add(0, log);
        return log;
    }

    public List<OperationLog> logs() { return List.copyOf(logs); }

    private Object inventoryLock(long productId) {
        return inventoryLocks.computeIfAbsent(productId, ignored -> new Object());
    }
}
