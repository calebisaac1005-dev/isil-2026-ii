package com.isil.edu.pe.pedidos.reportes.repository.projection;

/**
 * PA4 - Conteos de revisión calculados con SQL agregado.
 */
public record EstadisticaRevisionProjection(
    long totalPedidos,
    long totalRevisados,
    long totalPendientes
) { }
