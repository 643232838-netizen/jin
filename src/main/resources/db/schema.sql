-- 用户表
CREATE TABLE users (
    id BIGINT PRIMARY KEY,
    username VARCHAR(50) NOT NULL UNIQUE,
    password VARCHAR(100) NOT NULL,
    full_name VARCHAR(100) NOT NULL,
    enabled TINYINT NOT NULL DEFAULT 1
);

-- 角色表
CREATE TABLE roles (
    id BIGINT PRIMARY KEY,
    code VARCHAR(30) NOT NULL UNIQUE,
    name VARCHAR(50) NOT NULL
);

-- 权限表
CREATE TABLE permissions (
    id BIGINT PRIMARY KEY,
    code VARCHAR(50) NOT NULL UNIQUE,
    name VARCHAR(100) NOT NULL
);

-- 用户角色关联
CREATE TABLE user_roles (
    user_id BIGINT NOT NULL,
    role_id BIGINT NOT NULL,
    PRIMARY KEY (user_id, role_id)
);

-- 角色权限关联
CREATE TABLE role_permissions (
    role_id BIGINT NOT NULL,
    permission_id BIGINT NOT NULL,
    PRIMARY KEY (role_id, permission_id)
);

-- 商品表
CREATE TABLE products (
    id BIGINT PRIMARY KEY,
    sku VARCHAR(50) NOT NULL UNIQUE,
    name VARCHAR(100) NOT NULL,
    description VARCHAR(255),
    unit_price DECIMAL(12,2) NOT NULL,
    alert_threshold INT NOT NULL
);

-- 库存表
CREATE TABLE inventories (
    product_id BIGINT PRIMARY KEY,
    quantity INT NOT NULL DEFAULT 0
);

-- 出入库/调整流水
CREATE TABLE stock_movements (
    id BIGINT PRIMARY KEY,
    product_id BIGINT NOT NULL,
    movement_type VARCHAR(20) NOT NULL,
    quantity INT NOT NULL,
    before_quantity INT NOT NULL,
    after_quantity INT NOT NULL,
    operator_name VARCHAR(100) NOT NULL,
    reason VARCHAR(255) NOT NULL,
    operation_time TIMESTAMP NOT NULL
);

-- 操作日志表（只读，不允许物理删除）
CREATE TABLE operation_logs (
    id BIGINT PRIMARY KEY,
    username VARCHAR(50) NOT NULL,
    operation_time TIMESTAMP NOT NULL,
    action VARCHAR(100) NOT NULL,
    detail VARCHAR(500) NOT NULL
);
