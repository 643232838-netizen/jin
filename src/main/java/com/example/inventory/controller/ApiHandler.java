package com.example.inventory.controller;

import com.example.inventory.dao.InMemoryDatabase;
import com.example.inventory.model.Permission;
import com.example.inventory.model.Product;
import com.example.inventory.model.StockMovement;
import com.example.inventory.model.User;
import com.example.inventory.security.AuthContext;
import com.example.inventory.security.Rbac;
import com.example.inventory.service.*;
import com.example.inventory.util.HttpUtil;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class ApiHandler implements HttpHandler {
    private final InMemoryDatabase db = new InMemoryDatabase();
    private final OperationLogService operationLogService = new OperationLogService(db);
    private final UserService userService = new UserService(db, operationLogService);
    private final ProductService productService = new ProductService(db, operationLogService);
    private final InventoryService inventoryService = new InventoryService(db, operationLogService);
    private final ReportService reportService = new ReportService(db);

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        try {
            AuthContext auth = authenticate(exchange);
            if (auth == null) {
                exchange.getResponseHeaders().set("WWW-Authenticate", "Basic realm=inventory");
                HttpUtil.send(exchange, 401, HttpUtil.unauthorizedJson());
                return;
            }
            String method = exchange.getRequestMethod();
            String path = exchange.getRequestURI().getPath();
            String body = HttpUtil.readBody(exchange);
            Map<String, String> payload = JsonUtil.parseFlatJson(body);

            if (path.equals("/api/products") && method.equals("POST")) {
                require(auth, Permission.PRODUCT_MANAGE);
                Product product = productService.create(payload, auth.user().username());
                HttpUtil.send(exchange, 200, ok(productJson(product)));
                return;
            }
            if (path.equals("/api/products") && method.equals("GET")) {
                require(auth, Permission.PRODUCT_VIEW);
                HttpUtil.send(exchange, 200, ok(productService.list().stream().map(this::productJson).collect(Collectors.joining(",", "[", "]"))));
                return;
            }
            if (path.equals("/api/inventory/inbound") && method.equals("POST")) {
                require(auth, Permission.STOCK_IN);
                HttpUtil.send(exchange, 200, ok(movementJson(inventoryService.inbound(payload, auth.user().username()))));
                return;
            }
            if (path.equals("/api/inventory/outbound") && method.equals("POST")) {
                require(auth, Permission.STOCK_OUT);
                HttpUtil.send(exchange, 200, ok(movementJson(inventoryService.outbound(payload, auth.user().username()))));
                return;
            }
            if (path.equals("/api/inventory/adjust") && method.equals("POST")) {
                require(auth, Permission.STOCK_ADJUST);
                HttpUtil.send(exchange, 200, ok(movementJson(inventoryService.adjust(payload, auth.user().username()))));
                return;
            }
            if (path.equals("/api/inventory") && method.equals("GET")) {
                require(auth, Permission.INVENTORY_VIEW);
                HttpUtil.send(exchange, 200, ok(mapListJson(inventoryService.inventoryList())));
                return;
            }
            if (path.equals("/api/inventory/alerts") && method.equals("GET")) {
                require(auth, Permission.INVENTORY_VIEW);
                HttpUtil.send(exchange, 200, ok(mapListJson(inventoryService.alerts())));
                return;
            }
            if (path.equals("/api/inventory/movements") && method.equals("GET")) {
                require(auth, Permission.MOVEMENT_VIEW);
                HttpUtil.send(exchange, 200, ok(inventoryService.movements().stream().map(this::movementJson).collect(Collectors.joining(",", "[", "]"))));
                return;
            }
            if (path.equals("/api/logs") && method.equals("GET")) {
                require(auth, Permission.LOG_VIEW);
                String json = operationLogService.list().stream().map(log -> String.format("{\"id\":%d,\"username\":%s,\"operationTime\":%s,\"action\":%s,\"detail\":%s}",
                        log.id(), q(log.username()), q(log.operationTime().toString()), q(log.action()), q(log.detail()))).collect(Collectors.joining(",", "[", "]"));
                HttpUtil.send(exchange, 200, ok(json));
                return;
            }
            if (path.equals("/api/users") && method.equals("GET")) {
                require(auth, Permission.USER_ROLE_ASSIGN);
                String json = userService.list().stream().map(this::userJson).collect(Collectors.joining(",", "[", "]"));
                HttpUtil.send(exchange, 200, ok(json));
                return;
            }
            if (path.matches("/api/users/\\d+/roles") && method.equals("PUT")) {
                require(auth, Permission.USER_ROLE_ASSIGN);
                long userId = Long.parseLong(path.split("/")[3]);
                User user = userService.assignRoles(userId, JsonUtil.parseStringArray(payload.get("roles")), auth.user().username());
                HttpUtil.send(exchange, 200, ok(userJson(user)));
                return;
            }
            if (path.equals("/api/reports/inventory-summary") && method.equals("GET")) {
                require(auth, Permission.REPORT_VIEW);
                HttpUtil.send(exchange, 200, ok(mapListJson(reportService.inventorySummary())));
                return;
            }
            if (path.equals("/api/reports/stock-details") && method.equals("GET")) {
                require(auth, Permission.REPORT_VIEW);
                Map<String, String> query = queryParams(exchange.getRequestURI().getRawQuery());
                LocalDateTime start = LocalDateTime.parse(query.get("start"));
                LocalDateTime end = LocalDateTime.parse(query.get("end"));
                String json = reportService.stockDetail(start, end).stream().map(this::movementJson).collect(Collectors.joining(",", "[", "]"));
                HttpUtil.send(exchange, 200, ok(json));
                return;
            }
            if (path.equals("/api/reports/inventory-summary/export") && method.equals("GET")) {
                require(auth, Permission.REPORT_EXPORT);
                HttpUtil.sendBytes(exchange, 200, "application/vnd.ms-excel", "attachment; filename=inventory-summary.xls", reportService.exportInventoryExcel());
                return;
            }
            if (path.equals("/api/reports/stock-details/export") && method.equals("GET")) {
                require(auth, Permission.REPORT_EXPORT);
                Map<String, String> query = queryParams(exchange.getRequestURI().getRawQuery());
                LocalDateTime start = LocalDateTime.parse(query.get("start"));
                LocalDateTime end = LocalDateTime.parse(query.get("end"));
                HttpUtil.sendBytes(exchange, 200, "application/vnd.ms-excel", "attachment; filename=stock-details.xls", reportService.exportStockDetailExcel(start, end));
                return;
            }
            HttpUtil.send(exchange, 404, "{\"success\":false,\"message\":\"接口不存在\"}");
        } catch (IllegalArgumentException ex) {
            HttpUtil.send(exchange, 400, "{\"success\":false,\"message\":" + q(ex.getMessage()) + "}");
        } catch (SecurityException ex) {
            HttpUtil.send(exchange, 403, "{\"success\":false,\"message\":" + q(ex.getMessage()) + "}");
        } catch (Exception ex) {
            HttpUtil.send(exchange, 500, "{\"success\":false,\"message\":" + q(ex.getMessage()) + "}");
        }
    }

    private AuthContext authenticate(HttpExchange exchange) {
        String[] pair = HttpUtil.basicAuth(exchange.getRequestHeaders().getFirst("Authorization"));
        if (pair == null || pair.length < 2) return null;
        return db.userByUsername(pair[0]).filter(user -> user.password().equals(pair[1])).map(AuthContext::new).orElse(null);
    }

    private void require(AuthContext auth, Permission permission) {
        if (!Rbac.hasPermission(auth, permission)) throw new SecurityException("无权限访问");
    }

    private Map<String, String> queryParams(String rawQuery) {
        if (rawQuery == null || rawQuery.isBlank()) return Map.of();
        return java.util.Arrays.stream(rawQuery.split("&"))
                .map(s -> s.split("=", 2)).collect(Collectors.toMap(a -> a[0], a -> java.net.URLDecoder.decode(a[1], java.nio.charset.StandardCharsets.UTF_8)));
    }

    private String ok(String dataJson) { return "{\"success\":true,\"message\":\"OK\",\"data\":" + dataJson + "}"; }
    private String q(String value) { return JsonUtil.quote(value); }

    private String productJson(Product product) {
        return String.format("{\"id\":%d,\"sku\":%s,\"name\":%s,\"description\":%s,\"unitPrice\":%.2f,\"alertThreshold\":%d}",
                product.id(), q(product.sku()), q(product.name()), q(product.description()), product.unitPrice(), product.alertThreshold());
    }

    private String movementJson(StockMovement movement) {
        return String.format("{\"id\":%d,\"productId\":%d,\"type\":%s,\"quantity\":%d,\"beforeQuantity\":%d,\"afterQuantity\":%d,\"operator\":%s,\"reason\":%s,\"operationTime\":%s}",
                movement.id(), movement.productId(), q(movement.type().name()), movement.quantity(), movement.beforeQuantity(), movement.afterQuantity(), q(movement.operator()), q(movement.reason()), q(movement.operationTime().toString()));
    }

    private String userJson(User user) {
        String roles = user.roles().stream().map(Enum::name).map(JsonUtil::quote).collect(Collectors.joining(",", "[", "]"));
        return String.format("{\"id\":%d,\"username\":%s,\"fullName\":%s,\"roles\":%s}", user.id(), q(user.username()), q(user.fullName()), roles);
    }

    private String mapListJson(List<Map<String, Object>> items) {
        return items.stream().map(item -> item.entrySet().stream()
                .map(e -> q(e.getKey()) + ":" + valueJson(e.getValue()))
                .collect(Collectors.joining(",", "{", "}"))).collect(Collectors.joining(",", "[", "]"));
    }

    private String valueJson(Object value) {
        if (value instanceof Number || value instanceof Boolean) return String.valueOf(value);
        return q(String.valueOf(value));
    }
}
