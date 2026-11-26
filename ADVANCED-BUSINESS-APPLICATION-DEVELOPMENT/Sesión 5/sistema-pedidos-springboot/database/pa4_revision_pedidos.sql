-- =====================================================================
-- PA4 - Módulo de revisión y trazabilidad de pedidos (MySQL 8.x)
-- Estudiante: Caleb Isaac Sotomayor Castillo - NRC 4622
--
-- Ejecutar con una cuenta administradora DESPUÉS de que exista la tabla
-- pedido (creada por el proyecto base / Hibernate):
--   mysql -u root -p < database/pa4_revision_pedidos.sql
--
-- El script es idempotente: puede ejecutarse más de una vez.
-- Las contraseñas son SOLO de laboratorio; en otro entorno se entregan a
-- las aplicaciones con DB_URL / DB_USERNAME / DB_PASSWORD.
-- =====================================================================

USE pedidosdb;

-- 1) Atributo revisado en pedido (valor inicial false).
SET @existe_columna := (
  SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = 'pedidosdb' AND TABLE_NAME = 'pedido' AND COLUMN_NAME = 'revisado'
);
SET @ddl := IF(@existe_columna = 0,
  'ALTER TABLE pedido ADD COLUMN revisado BOOLEAN NOT NULL DEFAULT FALSE',
  'SELECT ''columna pedido.revisado ya existe'' AS info');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 2) Trazabilidad de la revisión.
--    fk_pedido_revision_pedido -> integridad referencial con pedido.
--    uk_pedido_revision_pedido -> impide más de una revisión confirmada por pedido.
CREATE TABLE IF NOT EXISTS pedido_revision (
  id             BIGINT       NOT NULL AUTO_INCREMENT,
  pedido_id      BIGINT       NOT NULL,
  observacion    VARCHAR(500) NOT NULL,
  fecha_revision DATETIME     NOT NULL,
  PRIMARY KEY (id),
  CONSTRAINT uk_pedido_revision_pedido UNIQUE (pedido_id),
  CONSTRAINT fk_pedido_revision_pedido FOREIGN KEY (pedido_id)
    REFERENCES pedido (id)
    ON UPDATE RESTRICT ON DELETE RESTRICT
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

-- 3) Usuario de solo lectura de pedidos-reportes-service (puerto 8083).
CREATE USER IF NOT EXISTS 'spedidos_reportes'@'localhost' IDENTIFIED BY 'ReportesDemo2026!';
GRANT SELECT ON pedidosdb.pedido TO 'spedidos_reportes'@'localhost';
GRANT SELECT ON pedidosdb.pedido_revision TO 'spedidos_reportes'@'localhost';
FLUSH PRIVILEGES;
