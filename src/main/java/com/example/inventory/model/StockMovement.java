package com.example.inventory.model;

import java.time.LocalDateTime;

public record StockMovement(long id, long productId, MovementType type, int quantity, int beforeQuantity,
                            int afterQuantity, String operator, String reason, LocalDateTime operationTime) {
}
