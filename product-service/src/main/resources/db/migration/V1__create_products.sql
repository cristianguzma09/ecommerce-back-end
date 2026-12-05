CREATE TABLE products (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    name        VARCHAR(120)   NOT NULL,
    description VARCHAR(500),
    category    VARCHAR(60)    NOT NULL,
    price       DECIMAL(12, 2) NOT NULL,
    active      BOOLEAN        NOT NULL DEFAULT TRUE,
    created_at  DATETIME(6)    NOT NULL,
    created_by  VARCHAR(50),
    updated_at  DATETIME(6),
    updated_by  VARCHAR(50),
    INDEX idx_products_name (name),
    INDEX idx_products_category (category),
    INDEX idx_products_active (active)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;
