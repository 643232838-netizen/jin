package com.example.inventory.service;

import com.example.inventory.dao.InMemoryDatabase;
import com.example.inventory.model.OperationLog;
import java.util.List;

public class OperationLogService {
    private final InMemoryDatabase db;

    public OperationLogService(InMemoryDatabase db) {
        this.db = db;
    }

    public void log(String username, String action, String detail) {
        db.saveLog(username, action, detail);
    }

    public List<OperationLog> list() {
        return db.logs();
    }
}
