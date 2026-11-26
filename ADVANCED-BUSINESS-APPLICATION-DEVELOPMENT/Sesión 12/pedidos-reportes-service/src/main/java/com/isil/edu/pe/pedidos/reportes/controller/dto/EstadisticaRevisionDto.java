package com.isil.edu.pe.pedidos.reportes.controller.dto;

import com.isil.edu.pe.pedidos.reportes.service.domain.EstadisticaRevision;
import java.math.BigDecimal;

/**
 * PA4 - DTO JSON de {@code GET /api/v1/pedidos/estadisticas/revisiones}.
 */
public record EstadisticaRevisionDto(
    long totalPedidos,
    long totalRevisados,
    long totalPendientes,
    BigDecimal porcentajeRevisado
) {

  public static EstadisticaRevisionDto from(EstadisticaRevision estadistica) {
    return new EstadisticaRevisionDto(
        estadistica.totalPedidos(),
        estadistica.totalRevisados(),
        estadistica.totalPendientes(),
        estadistica.porcentajeRevisado());
  }
}
