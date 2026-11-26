package com.isil.edu.pe.pedidos.reportes.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.isil.edu.pe.pedidos.reportes.repository.projection.EstadisticaRevisionProjection;
import com.isil.edu.pe.pedidos.reportes.service.domain.PedidoRevision;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

/**
 * PA4 - Integración Spring JDBC + H2 de las consultas de revisión
 * (datos: src/test/resources/pa4/data.sql).
 */
@SpringBootTest
@ActiveProfiles("test")
class PedidoRevisionReporteJdbcRepositoryTest {

  @Autowired
  private PedidoRevisionReporteJdbcRepository repository;

  @Test
  @DisplayName("Filtra revisados con SQL parametrizado e incluye observación y fecha de revisión")
  void listarRevisadosIncluyeTrazabilidad() {
    // Arrange: datos de src/test/resources/pa4/data.sql (pedido 1 revisado; 2 y 3 pendientes)

    // Act
    List<PedidoRevision> revisados = repository.listarPorRevisado(true);

    // Assert
    assertEquals(1, revisados.size());
    PedidoRevision pedido = revisados.get(0);
    assertEquals(1L, pedido.id());
    assertTrue(pedido.revisado());
    assertEquals("Conforme con el cliente", pedido.observacion());
    assertEquals(9, pedido.fechaRevision().getHour());
  }

  @Test
  @DisplayName("Filtra pendientes sin datos de revisión y ordena por id descendente")
  void listarPendientesSinTrazabilidad() {
    // Arrange: datos de src/test/resources/pa4/data.sql (pedido 1 revisado; 2 y 3 pendientes)

    // Act
    List<PedidoRevision> pendientes = repository.listarPorRevisado(false);

    // Assert
    assertEquals(List.of(3L, 2L), pendientes.stream().map(PedidoRevision::id).toList());
    assertNull(pendientes.get(0).observacion());
    assertNull(pendientes.get(0).fechaRevision());
  }

  @Test
  @DisplayName("Calcula total, revisados y pendientes con una consulta agregada")
  void obtenerEstadisticasCuentaPorEstado() {
    // Arrange: datos de src/test/resources/pa4/data.sql (pedido 1 revisado; 2 y 3 pendientes)

    // Act
    EstadisticaRevisionProjection estadisticas = repository.obtenerEstadisticas();

    // Assert
    assertEquals(3, estadisticas.totalPedidos());
    assertEquals(1, estadisticas.totalRevisados());
    assertEquals(2, estadisticas.totalPendientes());
  }
}
