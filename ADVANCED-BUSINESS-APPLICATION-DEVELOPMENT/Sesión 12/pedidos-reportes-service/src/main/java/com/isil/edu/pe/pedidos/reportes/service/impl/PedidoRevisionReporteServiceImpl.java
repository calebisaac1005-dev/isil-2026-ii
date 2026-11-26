package com.isil.edu.pe.pedidos.reportes.service.impl;

import com.isil.edu.pe.pedidos.reportes.repository.PedidoRevisionReporteJdbcRepository;
import com.isil.edu.pe.pedidos.reportes.repository.projection.EstadisticaRevisionProjection;
import com.isil.edu.pe.pedidos.reportes.service.PedidoRevisionReporteService;
import com.isil.edu.pe.pedidos.reportes.service.domain.EstadisticaRevision;
import com.isil.edu.pe.pedidos.reportes.service.domain.EstadoRevision;
import com.isil.edu.pe.pedidos.reportes.service.domain.PedidoRevision;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * PA4 - Valida el estado solicitado y calcula el porcentaje de revisión.
 */
@Service
@Transactional(readOnly = true)
public class PedidoRevisionReporteServiceImpl implements PedidoRevisionReporteService {

  private static final BigDecimal CIEN = BigDecimal.valueOf(100);

  private final PedidoRevisionReporteJdbcRepository repository;

  public PedidoRevisionReporteServiceImpl(PedidoRevisionReporteJdbcRepository repository) {
    this.repository = repository;
  }

  @Override
  public List<PedidoRevision> listarPorEstado(String estado) {
    EstadoRevision filtro = EstadoRevision.desdeParametro(estado);
    return filtro == null
        ? repository.listarTodos()
        : repository.listarPorRevisado(filtro.revisado());
  }

  @Override
  public EstadisticaRevision obtenerEstadisticas() {
    EstadisticaRevisionProjection conteos = repository.obtenerEstadisticas();
    return new EstadisticaRevision(
        conteos.totalPedidos(),
        conteos.totalRevisados(),
        conteos.totalPendientes(),
        calcularPorcentaje(conteos.totalRevisados(), conteos.totalPedidos()));
  }

  static BigDecimal calcularPorcentaje(long revisados, long total) {
    if (total <= 0) {
      return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
    }
    return BigDecimal.valueOf(revisados)
        .multiply(CIEN)
        .divide(BigDecimal.valueOf(total), 2, RoundingMode.HALF_UP);
  }
}
