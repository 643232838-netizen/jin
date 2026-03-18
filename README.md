# 企业级库存管理系统标准版

这是一个可直接运行的标准版库存管理系统后端示例，采用 **Controller / Service / Dao** 分层设计，覆盖角色权限、入出库流程、库存预警、报表导出、操作日志等核心能力。

> 说明：为保证在离线环境中可直接运行，项目使用 JDK 自带 `HttpServer` 实现 RESTful 服务，并提供完整数据库表结构 SQL 设计文件。

## 功能清单

### 1. 角色权限体系
- **管理员**：拥有全部权限，可查看用户并分配角色。
- **仓管**：可查看商品、入库、出库、库存调整、库存查询、报表查看/导出、日志查看。
- **财务**：可查看库存、流水、报表与日志。

### 2. 核心业务流程
- 商品入库
- 商品出库
- 库存查询
- 库存修改记录
- 低库存预警（库存小于等于阈值即预警）

### 3. 报表与导出
- 库存汇总报表
- 出入库明细报表
- Excel 兼容导出（Spreadsheet XML，可直接被 Excel 打开）

### 4. 操作日志
- 记录：谁、什么时间、做了什么、具体说明
- 日志只提供查询接口，不提供删除接口

## 目录结构

```text
src/main/java/com/example/inventory
├── controller   # REST 接口分发
├── service      # 业务逻辑层
├── dao          # 数据访问层（此示例为内存 DAO）
├── model        # 领域模型
├── security     # RBAC 权限控制
└── util         # HTTP/工具类
```

## 默认账号

- 管理员：`admin / Admin123!`
- 仓管：`keeper / Keeper123!`
- 财务：`finance / Finance123!`

## 启动方式

```bash
javac -encoding UTF-8 $(find src/main/java -name '*.java') -d out
java -cp out com.example.inventory.InventoryApplication
```

启动后服务地址：`http://localhost:8080`

## 典型接口示例

### 创建商品
```bash
curl -u admin:Admin123! -X POST http://localhost:8080/api/products \
  -H 'Content-Type: application/json' \
  -d '{"sku":"SKU-1001","name":"企业交换机","description":"标准版网络设备","unitPrice":899.00,"alertThreshold":10}'
```

### 商品入库
```bash
curl -u keeper:Keeper123! -X POST http://localhost:8080/api/inventory/inbound \
  -H 'Content-Type: application/json' \
  -d '{"productId":1,"quantity":50,"reason":"采购入库"}'
```

### 商品出库
```bash
curl -u keeper:Keeper123! -X POST http://localhost:8080/api/inventory/outbound \
  -H 'Content-Type: application/json' \
  -d '{"productId":1,"quantity":5,"reason":"项目领用"}'
```

### 库存报表
```bash
curl -u finance:Finance123! http://localhost:8080/api/reports/inventory-summary
```

### Excel 导出
```bash
curl -u finance:Finance123! -OJ http://localhost:8080/api/reports/inventory-summary/export
```

## RESTful API 列表

- `POST /api/products`：创建商品
- `GET /api/products`：商品列表
- `POST /api/inventory/inbound`：商品入库
- `POST /api/inventory/outbound`：商品出库
- `POST /api/inventory/adjust`：库存调整
- `GET /api/inventory`：库存查询
- `GET /api/inventory/alerts`：库存预警
- `GET /api/inventory/movements`：库存修改记录/出入库记录
- `GET /api/reports/inventory-summary`：库存汇总报表
- `GET /api/reports/stock-details?start=2026-03-18T00:00:00&end=2026-03-18T23:59:59`：出入库明细报表
- `GET /api/reports/inventory-summary/export`：导出库存汇总 Excel
- `GET /api/reports/stock-details/export?...`：导出出入库明细 Excel
- `GET /api/logs`：查看日志
- `GET /api/users`：用户列表
- `PUT /api/users/{id}/roles`：管理员分配角色

## 数据库设计

数据库表结构见：`src/main/resources/db/schema.sql`
