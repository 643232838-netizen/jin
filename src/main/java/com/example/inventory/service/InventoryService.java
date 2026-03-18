package com.example.inventory.service;

import com.example.inventory.dao.InMemoryDatabase;
import com.example.inventory.model.*;
import java.util.List;
import java.util.Map;

public class InventoryService {
    private final InMemoryDatabase db;
    private final OperationLogService logService;

    public InventoryService(InMemoryDatabase db, OperationLogService logService) {
        this.db = db;
        this.logService = logService;
    }

    public StockMovement inbound(Map<String, String> payload, String operator) { return operate(payload, operator, MovementType.INBOUND); }
    public StockMovement outbound(Map<String, String> payload, String operator) { return operate(payload, operator, MovementType.OUTBOUND); }

    public StockMovement adjust(Map<String, String> payload, String operator) {
        long productId = Long.parseLong(required(payload, "productId"));
        Product product = db.productById(productId).orElseThrow(() -> new IllegalArgumentException("商品不存在"));
        int before = db.inventoryOf(productId);
        int target = Integer.parseInt(required(payload, "targetQuantity"));
        db.setInventory(productId, target);
        StockMovement movement = db.saveMovement(productId, MovementType.ADJUSTMENT, Math.abs(target - before), before, target, operator, required(payload, "reason"));
        logService.log(operator, "ADJUST_STOCK", "调整库存: " + product.sku() + " 从 " + before + " 到 " + target);
        return movement;
    }

    private StockMovement operate(Map<String, String> payload, String operator, MovementType type) {
        long productId = Long.parseLong(required(payload, "productId"));
        Product product = db.productById(productId).orElseThrow(() -> new IllegalArgumentException("商品不存在"));
        int quantity = Integer.parseInt(required(payload, "quantity"));
        int before = db.inventoryOf(productId);
        int after = type == MovementType.INBOUND ? before + quantity : before - quantity;
        if (after < 0) throw new IllegalArgumentException("库存不足");
        db.setInventory(productId, after);
        StockMovement movement = db.saveMovement(productId, type, quantity, before, after, operator, required(payload, "reason"));
        logService.log(operator, type.name(), (type == MovementType.INBOUND ? "入库" : "出库") + ": " + product.sku() + ", 数量 " + quantity);
        return movement;
    }

    public List<Map<String, Object>> inventoryList() {
        return db.products().stream().sorted(java.util.Comparator.comparingLong(Product::id)).map(product -> {
            int quantity = db.inventoryOf(product.id());
            boolean alert = quantity <= product.alertThreshold();
            return Map.<String, Object>of(
                    "productId", product.id(), "sku", product.sku(), "productName", product.name(),
                    "quantity", quantity, "alertThreshold", product.alertThreshold(), "alert", alert
            );
        }).toList();
    }

    public List<Map<String, Object>> alerts() {
        return inventoryList().stream().filter(item -> (Boolean) item.get("alert")).toList();
    }

    public List<StockMovement> movements() { return db.movements(); }

    private String required(Map<String, String> payload, String key) {
        String value = payload.get(key);
        if (value == null || value.isBlank()) throw new IllegalArgumentException(key + " 不能为空");
        return value;
    }
}
