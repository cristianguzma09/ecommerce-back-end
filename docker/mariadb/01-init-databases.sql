-- Una base de datos por microservicio (patron database-per-service) en una sola instancia MariaDB.
CREATE DATABASE IF NOT EXISTS users_db     CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE IF NOT EXISTS products_db  CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE IF NOT EXISTS inventory_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE IF NOT EXISTS orders_db    CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE IF NOT EXISTS audit_db     CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

-- El usuario de aplicacion lo crea la imagen oficial a partir de MARIADB_USER / MARIADB_PASSWORD.
GRANT ALL PRIVILEGES ON users_db.*     TO 'ecommerce'@'%';
GRANT ALL PRIVILEGES ON products_db.*  TO 'ecommerce'@'%';
GRANT ALL PRIVILEGES ON inventory_db.* TO 'ecommerce'@'%';
GRANT ALL PRIVILEGES ON orders_db.*    TO 'ecommerce'@'%';
GRANT ALL PRIVILEGES ON audit_db.*     TO 'ecommerce'@'%';
FLUSH PRIVILEGES;
