CREATE TABLE inventory (
    product_id   BIGINT       PRIMARY KEY,
    product_name VARCHAR(120) NOT NULL,
    quantity     INT          NOT NULL DEFAULT 0,
    version      BIGINT       NOT NULL DEFAULT 0,
    created_at   DATETIME(6)  NOT NULL,
    created_by   VARCHAR(50),
    updated_at   DATETIME(6),
    updated_by   VARCHAR(50),
    CONSTRAINT ck_inventory_quantity CHECK (quantity >= 0)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE TABLE inventory_movements (
    id                 BIGINT AUTO_INCREMENT PRIMARY KEY,
    product_id         BIGINT       NOT NULL,
    type               VARCHAR(10)  NOT NULL,
    quantity           INT          NOT NULL,
    resulting_quantity INT          NOT NULL,
    reason             VARCHAR(200),
    username           VARCHAR(50)  NOT NULL,
    created_at         DATETIME(6)  NOT NULL,
    INDEX idx_movements_product (product_id),
    CONSTRAINT fk_movements_inventory FOREIGN KEY (product_id) REFERENCES inventory (product_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;
