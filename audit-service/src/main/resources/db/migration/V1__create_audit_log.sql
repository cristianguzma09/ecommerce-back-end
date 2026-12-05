CREATE TABLE audit_log (
    id        BIGINT AUTO_INCREMENT PRIMARY KEY,
    service   VARCHAR(50)  NOT NULL,
    entity    VARCHAR(50)  NOT NULL,
    entity_id VARCHAR(50),
    action    VARCHAR(30)  NOT NULL,
    username  VARCHAR(50)  NOT NULL,
    details   VARCHAR(1000),
    timestamp DATETIME(6)  NOT NULL,
    INDEX idx_audit_entity (entity),
    INDEX idx_audit_username (username),
    INDEX idx_audit_timestamp (timestamp)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;
