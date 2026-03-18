package com.example.inventory.service;

import com.example.inventory.dao.InMemoryDatabase;
import com.example.inventory.model.Product;
import java.util.List;
import java.util.Map;

public class ProductService {
    private final InMemoryDatabase db;
    private final OperationLogService logService;

    public ProductService(InMemoryDatabase db, OperationLogService logService) {
        this.db = db;
        this.logService = logService;
    }

    public Product create(Map<String, String> payload, String operator) {
        String sku = required(payload, "sku");
        db.productBySku(sku).ifPresent(p -> { throw new IllegalArgumentException("SKU 已存在"); });
        Product product = db.saveProduct(sku, required(payload, "name"), payload.getOrDefault("description", ""),
                Double.parseDouble(required(payload, "unitPrice")), Integer.parseInt(required(payload, "alertThreshold")));
        logService.log(operator, "CREATE_PRODUCT", "创建商品: " + product.sku());
        return product;
    }

    public List<Product> list() { return db.products().stream().sorted(java.util.Comparator.comparingLong(Product::id)).toList(); }

    private String required(Map<String, String> payload, String key) {
        String value = payload.get(key);
        if (value == null || value.isBlank()) throw new IllegalArgumentException(key + " 不能为空");
        return value;
    }
}
