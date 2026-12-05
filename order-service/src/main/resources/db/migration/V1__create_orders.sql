CREATE TABLE orders (
    id                BIGINT AUTO_INCREMENT PRIMARY KEY,
    customer_username VARCHAR(50)    NOT NULL,
    status            VARCHAR(20)    NOT NULL,
    random_order      BOOLEAN        NOT NULL DEFAULT FALSE,
    order_date        DATETIME(6)    NOT NULL,
    subtotal          DECIMAL(14, 2) NOT NULL,
    discount_percent  DECIMAL(5, 2)  NOT NULL,
    discount_amount   DECIMAL(14, 2) NOT NULL,
    total             DECIMAL(14, 2) NOT NULL,
    applied_discounts VARCHAR(200),
    created_at        DATETIME(6)    NOT NULL,
    created_by        VARCHAR(50),
    updated_at        DATETIME(6),
    updated_by        VARCHAR(50),
    INDEX idx_orders_customer (customer_username),
    INDEX idx_orders_status (status)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE TABLE order_items (
    id           BIGINT AUTO_INCREMENT PRIMARY KEY,
    order_id     BIGINT         NOT NULL,
    product_id   BIGINT         NOT NULL,
    product_name VARCHAR(120)   NOT NULL,
    quantity     INT            NOT NULL,
    unit_price   DECIMAL(12, 2) NOT NULL,
    line_total   DECIMAL(14, 2) NOT NULL,
    INDEX idx_items_product (product_id),
    CONSTRAINT fk_items_order FOREIGN KEY (order_id) REFERENCES orders (id) ON DELETE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE TABLE discount_config (
    id                           BIGINT      PRIMARY KEY,
    start_date                   DATETIME(6) NOT NULL,
    end_date                     DATETIME(6) NOT NULL,
    active                       BOOLEAN     NOT NULL,
    frequent_customer_min_orders INT         NOT NULL DEFAULT 3,
    created_at                   DATETIME(6) NOT NULL,
    created_by                   VARCHAR(50),
    updated_at                   DATETIME(6),
    updated_by                   VARCHAR(50)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

-- Rango por defecto: desde hoy y durante 30 dias (editable por el administrador).
INSERT INTO discount_config (id, start_date, end_date, active, frequent_customer_min_orders, created_at, created_by)
VALUES (1, CURRENT_DATE, DATE_ADD(CURRENT_DATE, INTERVAL 30 DAY), TRUE, 3, NOW(6), 'system');
