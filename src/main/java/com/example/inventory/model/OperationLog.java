package com.example.inventory.model;

import java.time.LocalDateTime;

public record OperationLog(long id, String username, LocalDateTime operationTime, String action, String detail) {
}
