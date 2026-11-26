package com.isil.edu.pe.pedidos.reportes.controller.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.isil.edu.pe.pedidos.reportes.service.domain.PedidoRevision;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * PA4 - Representación JSON de un pedido y su estado de revisión.
 * {@code observacion} y {@code fechaRevision} se omiten si el pedido está pendiente.
 */
public record PedidoRevisionDto(
    Long id,
    String cliente,
    String productoCodigo,
    String productoNombre,
    int cantidad,
    BigDecimal total,
    LocalDateTime fecha,
    boolean revisado,
    String estado,
    @JsonInclude(JsonInclude.Include.NON_NULL) String observacion,
    @JsonInclude(JsonInclude.Include.NON_NULL) LocalDateTime fechaRevision
) {

  public static PedidoRevisionDto from(PedidoRevision pedido) {
    return new PedidoRevisionDto(
        pedido.id(),
        pedido.cliente(),
        pedido.productoCodigo(),
        pedido.productoNombre(),
        pedido.cantidad(),
        pedido.total(),
        pedido.fecha(),
        pedido.revisado(),
        pedido.estado().name(),
        pedido.revisado() ? pedido.observacion() : null,
        pedido.revisado() ? pedido.fechaRevision() : null);
  }
}
