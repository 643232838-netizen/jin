package com.example.inventory.service;

import com.example.inventory.dao.InMemoryDatabase;
import com.example.inventory.model.Product;
import com.example.inventory.model.StockMovement;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public class ReportService {
    private final InMemoryDatabase db;

    public ReportService(InMemoryDatabase db) {
        this.db = db;
    }

    public List<Map<String, Object>> inventorySummary() {
        return db.products().stream().sorted(java.util.Comparator.comparingLong(Product::id)).map(product -> {
            int quantity = db.inventoryOf(product.id());
            double inventoryValue = quantity * product.unitPrice();
            return Map.<String, Object>of(
                    "sku", product.sku(), "productName", product.name(), "quantity", quantity,
                    "unitPrice", product.unitPrice(), "inventoryValue", inventoryValue,
                    "alertThreshold", product.alertThreshold(), "alert", quantity <= product.alertThreshold()
            );
        }).toList();
    }

    public List<StockMovement> stockDetail(LocalDateTime start, LocalDateTime end) {
        return db.movements().stream().filter(m -> !m.operationTime().isBefore(start) && !m.operationTime().isAfter(end)).toList();
    }

    public byte[] exportInventoryExcel() {
        StringBuilder xml = excelHeader("库存汇总");
        row(xml, "SKU", "商品名称", "库存数量", "单价", "库存金额", "预警阈值", "是否预警");
        inventorySummary().forEach(item -> row(xml,
                item.get("sku").toString(), item.get("productName").toString(), item.get("quantity").toString(),
                item.get("unitPrice").toString(), item.get("inventoryValue").toString(),
                item.get("alertThreshold").toString(), Boolean.TRUE.equals(item.get("alert")) ? "是" : "否"));
        return excelFooter(xml);
    }

    public byte[] exportStockDetailExcel(LocalDateTime start, LocalDateTime end) {
        StringBuilder xml = excelHeader("出入库明细");
        row(xml, "时间", "商品ID", "类型", "数量", "变更前", "变更后", "操作人", "原因");
        stockDetail(start, end).forEach(item -> row(xml,
                item.operationTime().toString(), String.valueOf(item.productId()), item.type().name(), String.valueOf(item.quantity()),
                String.valueOf(item.beforeQuantity()), String.valueOf(item.afterQuantity()), item.operator(), item.reason()));
        return excelFooter(xml);
    }

    private StringBuilder excelHeader(String sheetName) {
        return new StringBuilder("<?xml version=\"1.0\"?>")
                .append("<Workbook xmlns=\"urn:schemas-microsoft-com:office:spreadsheet\" ")
                .append("xmlns:ss=\"urn:schemas-microsoft-com:office:spreadsheet\"><Worksheet ss:Name=\"")
                .append(sheetName).append("\"><Table>");
    }

    private void row(StringBuilder sb, String... cells) {
        sb.append("<Row>");
        for (String cell : cells) {
            sb.append("<Cell><Data ss:Type=\"String\">").append(escape(cell)).append("</Data></Cell>");
        }
        sb.append("</Row>");
    }

    private byte[] excelFooter(StringBuilder sb) {
        sb.append("</Table></Worksheet></Workbook>");
        return sb.toString().getBytes(StandardCharsets.UTF_8);
    }

    private String escape(String value) {
        return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
