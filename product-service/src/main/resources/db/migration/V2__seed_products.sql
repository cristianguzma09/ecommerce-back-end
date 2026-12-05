-- Catalogo de ejemplo. El inventory-service siembra las existencias de los ids 1..12.
INSERT INTO products (id, name, description, category, price, active, created_at, created_by) VALUES
 (1,  'Portatil 14 pulgadas',  'Portatil 16GB RAM, 512GB SSD',        'Tecnologia', 3200000.00, TRUE,  NOW(6), 'system'),
 (2,  'Mouse inalambrico',     'Mouse ergonomico 2.4GHz',             'Tecnologia',   65000.00, TRUE,  NOW(6), 'system'),
 (3,  'Teclado mecanico',      'Teclado mecanico switches rojos',     'Tecnologia',  280000.00, TRUE,  NOW(6), 'system'),
 (4,  'Monitor 27 pulgadas',   'Monitor IPS QHD 75Hz',                'Tecnologia', 1150000.00, TRUE,  NOW(6), 'system'),
 (5,  'Audifonos bluetooth',   'Cancelacion de ruido activa',         'Audio',       420000.00, TRUE,  NOW(6), 'system'),
 (6,  'Parlante portatil',     'Resistente al agua IPX7',             'Audio',       230000.00, TRUE,  NOW(6), 'system'),
 (7,  'Silla ergonomica',      'Soporte lumbar ajustable',            'Hogar',       890000.00, TRUE,  NOW(6), 'system'),
 (8,  'Lampara de escritorio', 'LED con regulador de intensidad',     'Hogar',        95000.00, TRUE,  NOW(6), 'system'),
 (9,  'Cafetera espresso',     'Presion de 15 bares',                 'Hogar',       560000.00, TRUE,  NOW(6), 'system'),
 (10, 'Morral antirrobo',      'Compartimento para portatil de 15"',  'Accesorios',  180000.00, TRUE,  NOW(6), 'system'),
 (11, 'Cable USB-C',           'Cable trenzado 2 metros',             'Accesorios',   35000.00, TRUE,  NOW(6), 'system'),
 (12, 'Tablet 10 pulgadas',    'Modelo descontinuado',                'Tecnologia',  990000.00, FALSE, NOW(6), 'system');
