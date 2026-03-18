package com.example.inventory.model;

public record Product(long id, String sku, String name, String description, double unitPrice, int alertThreshold) {
}
