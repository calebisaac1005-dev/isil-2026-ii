-- 3 pedidos: 1 revisado (id 1) y 2 pendientes (id 2 y 3).
INSERT INTO pedido (id, cliente, producto_codigo, producto_nombre, precio_unitario, cantidad, total, fecha, revisado)
VALUES (1, 'Ana Torres', 'LAP-001', 'Laptop', 2500.00, 1, 2500.00, TIMESTAMP '2026-11-20 10:00:00', TRUE);
INSERT INTO pedido (id, cliente, producto_codigo, producto_nombre, precio_unitario, cantidad, total, fecha, revisado)
VALUES (2, 'Carlos Perez', 'MON-001', 'Monitor', 850.00, 2, 1700.00, TIMESTAMP '2026-11-21 11:00:00', FALSE);
INSERT INTO pedido (id, cliente, producto_codigo, producto_nombre, precio_unitario, cantidad, total, fecha, revisado)
VALUES (3, 'Diana Rojas', 'TEC-001', 'Teclado', 120.00, 1, 120.00, TIMESTAMP '2026-11-22 12:00:00', FALSE);

INSERT INTO pedido_revision (pedido_id, observacion, fecha_revision)
VALUES (1, 'Conforme con el cliente', TIMESTAMP '2026-11-23 09:30:00');
