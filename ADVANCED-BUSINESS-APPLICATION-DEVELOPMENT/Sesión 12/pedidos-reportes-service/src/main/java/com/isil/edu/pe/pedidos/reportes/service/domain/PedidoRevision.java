package com.isil.edu.pe.pedidos.reportes.service.domain;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * PA4 - Pedido con su estado de revisión. {@code observacion} y
 * {@code fechaRevision} son {@code null} mientras el pedido esté pendiente.
 */
public record PedidoRevision(
    Long id,
    String cliente,
    String productoCodigo,
    String productoNombre,
    int cantidad,
    BigDecimal total,
    LocalDateTime fecha,
    boolean revisado,
    String observacion,
    LocalDateTime fechaRevision
) {

  public EstadoRevision estado() {
    return EstadoRevision.de(revisado);
  }
}
