-- Existencias iniciales para el catalogo de ejemplo de product-service (ids 1..12).
INSERT INTO inventory (product_id, product_name, quantity, created_at, created_by) VALUES
 (1,  'Portatil 14 pulgadas',  15, NOW(6), 'system'),
 (2,  'Mouse inalambrico',     80, NOW(6), 'system'),
 (3,  'Teclado mecanico',      40, NOW(6), 'system'),
 (4,  'Monitor 27 pulgadas',   20, NOW(6), 'system'),
 (5,  'Audifonos bluetooth',   35, NOW(6), 'system'),
 (6,  'Parlante portatil',     30, NOW(6), 'system'),
 (7,  'Silla ergonomica',      10, NOW(6), 'system'),
 (8,  'Lampara de escritorio', 50, NOW(6), 'system'),
 (9,  'Cafetera espresso',     12, NOW(6), 'system'),
 (10, 'Morral antirrobo',      25, NOW(6), 'system'),
 (11, 'Cable USB-C',          150, NOW(6), 'system'),
 (12, 'Tablet 10 pulgadas',     0, NOW(6), 'system');

INSERT INTO inventory_movements (product_id, type, quantity, resulting_quantity, reason, username, created_at)
SELECT product_id, 'IN', quantity, quantity, 'Stock inicial', 'system', NOW(6) FROM inventory;
