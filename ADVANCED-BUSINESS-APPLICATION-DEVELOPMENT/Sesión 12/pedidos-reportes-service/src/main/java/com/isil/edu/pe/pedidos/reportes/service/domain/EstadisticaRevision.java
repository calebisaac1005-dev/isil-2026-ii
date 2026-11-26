package com.isil.edu.pe.pedidos.reportes.service.domain;

import java.math.BigDecimal;

/**
 * PA4 - Resumen estadístico de las revisiones de pedidos.
 */
public record EstadisticaRevision(
    long totalPedidos,
    long totalRevisados,
    long totalPendientes,
    BigDecimal porcentajeRevisado
) { }
