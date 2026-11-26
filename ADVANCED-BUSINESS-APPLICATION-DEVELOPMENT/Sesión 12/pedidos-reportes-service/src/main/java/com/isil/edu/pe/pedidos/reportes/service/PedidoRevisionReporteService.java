package com.isil.edu.pe.pedidos.reportes.service;

import com.isil.edu.pe.pedidos.reportes.service.domain.EstadisticaRevision;
import com.isil.edu.pe.pedidos.reportes.service.domain.PedidoRevision;
import java.util.List;

/**
 * PA4 - Consultas de negocio sobre la revisión de pedidos.
 */
public interface PedidoRevisionReporteService {

  /**
   * @param estado {@code PENDIENTE}, {@code REVISADO} o vacío/null para todos
   * @throws com.isil.edu.pe.pedidos.reportes.exception.ParametroInvalidoException estado inválido
   */
  List<PedidoRevision> listarPorEstado(String estado);

  EstadisticaRevision obtenerEstadisticas();
}
