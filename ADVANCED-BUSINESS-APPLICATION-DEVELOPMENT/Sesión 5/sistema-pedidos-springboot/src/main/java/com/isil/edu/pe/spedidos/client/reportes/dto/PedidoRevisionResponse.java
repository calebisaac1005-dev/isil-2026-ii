package com.isil.edu.pe.spedidos.client.reportes.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * PA4 - DTO de transporte de {@code GET /api/v1/pedidos/revisiones}.
 *
 * <p>Es independiente de la entidad JPA {@code Pedido}: las aplicaciones solo
 * comparten el contrato JSON. {@code observacion} y {@code fechaRevision}
 * llegan solo cuando el pedido está revisado.</p>
 */
public record PedidoRevisionResponse(
    Long id,
    String cliente,
    String productoCodigo,
    String productoNombre,
    int cantidad,
    BigDecimal total,
    LocalDateTime fecha,
    boolean revisado,
    String estado,
    String observacion,
    LocalDateTime fechaRevision
) { }
