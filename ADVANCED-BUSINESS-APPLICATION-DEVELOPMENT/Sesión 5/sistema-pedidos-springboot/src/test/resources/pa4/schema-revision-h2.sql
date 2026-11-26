-- Esquema PA4 para pruebas de integración con H2 (modo MySQL).
-- La tabla pedido (con la columna revisado) la crea Hibernate desde la entidad.
CREATE TABLE IF NOT EXISTS pedido_revision (
  id             BIGINT       NOT NULL AUTO_INCREMENT,
  pedido_id      BIGINT       NOT NULL,
  observacion    VARCHAR(500) NOT NULL,
  fecha_revision TIMESTAMP    NOT NULL,
  PRIMARY KEY (id),
  CONSTRAINT uk_pedido_revision_pedido UNIQUE (pedido_id),
  CONSTRAINT fk_pedido_revision_pedido FOREIGN KEY (pedido_id) REFERENCES pedido (id)
);
DELETE FROM pedido_revision;
DELETE FROM pedido;
