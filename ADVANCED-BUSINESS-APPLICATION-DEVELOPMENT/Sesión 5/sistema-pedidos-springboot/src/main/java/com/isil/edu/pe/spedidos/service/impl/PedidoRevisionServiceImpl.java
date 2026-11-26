package com.isil.edu.pe.spedidos.service.impl;

import com.isil.edu.pe.spedidos.exception.PedidoNoEncontradoException;
import com.isil.edu.pe.spedidos.exception.PedidoYaRevisadoException;
import com.isil.edu.pe.spedidos.exception.RevisionInvalidaException;
import com.isil.edu.pe.spedidos.repository.PedidoRevisionJdbcRepository;
import com.isil.edu.pe.spedidos.service.PedidoRevisionService;
import com.isil.edu.pe.spedidos.service.model.RevisionPedido;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * PA4 - Servicio transaccional de revisión de pedidos.
 *
 * <p><strong>Límite transaccional:</strong> {@link #revisarPedido} es el único
 * método con {@link Transactional @Transactional}. Dentro de él se ejecutan,
 * sobre la misma conexión MySQL:</p>
 * <ol>
 *   <li>{@code SELECT revisado ... FOR UPDATE} (bloqueo del pedido).</li>
 *   <li>{@code UPDATE pedido SET revisado = TRUE} (escritura 1).</li>
 *   <li>{@code INSERT INTO pedido_revision} (escritura 2).</li>
 * </ol>
 * <p>Cualquier {@link RuntimeException} propagada (validación, negocio o
 * {@code DataAccessException}) produce rollback de ambas escrituras. El bloque
 * no realiza llamadas HTTP a inventario-service ni a pedidos-reportes-service:
 * la transacción es local a MySQL.</p>
 */
@Service
public class PedidoRevisionServiceImpl implements PedidoRevisionService {

  static final int OBSERVACION_MAX = 500;

  private final PedidoRevisionJdbcRepository revisionRepository;

  public PedidoRevisionServiceImpl(PedidoRevisionJdbcRepository revisionRepository) {
    this.revisionRepository = revisionRepository;
  }

  @Override
  @Transactional
  public RevisionPedido revisarPedido(long pedidoId, String observacion) {
    String observacionValida = validar(pedidoId, observacion);

    boolean yaRevisado = revisionRepository.bloquearEstadoRevision(pedidoId)
        .orElseThrow(() -> new PedidoNoEncontradoException(pedidoId));
    if (yaRevisado) {
      throw new PedidoYaRevisadoException(pedidoId);
    }

    // Escritura 1: pedido.revisado = true (solo si seguía pendiente).
    if (revisionRepository.marcarComoRevisado(pedidoId) != 1) {
      throw new PedidoYaRevisadoException(pedidoId);
    }

    // Escritura 2: trazabilidad. Si falla, la escritura 1 se revierte.
    LocalDateTime fechaRevision = LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS);
    try {
      long revisionId = revisionRepository.insertarRevision(pedidoId, observacionValida, fechaRevision);
      return new RevisionPedido(revisionId, pedidoId, observacionValida, fechaRevision);
    } catch (DuplicateKeyException e) {
      // uk_pedido_revision_pedido: ya existe una revisión confirmada.
      throw new PedidoYaRevisadoException(pedidoId);
    }
  }

  private String validar(long pedidoId, String observacion) {
    if (pedidoId <= 0) {
      throw new RevisionInvalidaException("El ID del pedido debe ser mayor que cero.");
    }
    if (observacion == null || observacion.isBlank()) {
      throw new RevisionInvalidaException("La observación de la revisión es obligatoria.");
    }
    String limpia = observacion.trim();
    if (limpia.length() > OBSERVACION_MAX) {
      throw new RevisionInvalidaException(
          "La observación no puede superar " + OBSERVACION_MAX + " caracteres.");
    }
    return limpia;
  }
}
