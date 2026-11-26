package com.isil.edu.pe.spedidos.service.model;

import java.time.LocalDateTime;

/**
 * PA4 - Resultado de una revisión confirmada.
 */
public record RevisionPedido(
    long id,
    long pedidoId,
    String observacion,
    LocalDateTime fechaRevision
) { }
