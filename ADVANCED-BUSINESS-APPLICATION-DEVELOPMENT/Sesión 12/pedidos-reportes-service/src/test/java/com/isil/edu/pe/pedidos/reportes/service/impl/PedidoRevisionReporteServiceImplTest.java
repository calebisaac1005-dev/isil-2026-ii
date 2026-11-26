package com.isil.edu.pe.pedidos.reportes.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.mockito.ArgumentMatchers.anyBoolean;

import com.isil.edu.pe.pedidos.reportes.exception.ParametroInvalidoException;
import com.isil.edu.pe.pedidos.reportes.repository.PedidoRevisionReporteJdbcRepository;
import com.isil.edu.pe.pedidos.reportes.repository.projection.EstadisticaRevisionProjection;
import com.isil.edu.pe.pedidos.reportes.service.domain.EstadisticaRevision;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * PA4 - Pruebas unitarias del Service (JUnit 5 + Mockito, sin Spring).
 */
@ExtendWith(MockitoExtension.class)
class PedidoRevisionReporteServiceImplTest {

  @Mock
  private PedidoRevisionReporteJdbcRepository repository;

  @InjectMocks
  private PedidoRevisionReporteServiceImpl service;

  @Test
  @DisplayName("porcentajeRevisado se calcula en el Service con 2 decimales (1 de 3 = 33.33)")
  void calculaPorcentajeConDosDecimales() {
    // Arrange
    when(repository.obtenerEstadisticas()).thenReturn(new EstadisticaRevisionProjection(3, 1, 2));

    // Act
    EstadisticaRevision estadistica = service.obtenerEstadisticas();

    // Assert
    assertEquals(new BigDecimal("33.33"), estadistica.porcentajeRevisado());
    assertEquals(2, estadistica.totalPendientes());
  }

  @Test
  @DisplayName("Sin pedidos el porcentaje es 0.00 (sin división entre cero)")
  void sinPedidosPorcentajeCero() {
    // Arrange
    when(repository.obtenerEstadisticas()).thenReturn(new EstadisticaRevisionProjection(0, 0, 0));

    // Act
    EstadisticaRevision estadistica = service.obtenerEstadisticas();

    // Assert
    assertEquals(new BigDecimal("0.00"), estadistica.porcentajeRevisado());
  }

  @Test
  @DisplayName("Estado inválido se rechaza antes de consultar la base de datos")
  void estadoInvalidoNoConsultaRepositorio() {
    // Act
    ParametroInvalidoException error = assertThrows(ParametroInvalidoException.class,
        () -> service.listarPorEstado("ANULADO"));

    // Assert
    assertEquals("El parámetro estado debe ser PENDIENTE o REVISADO; se recibió 'ANULADO'.", error.getMessage());
    verifyNoInteractions(repository);
  }

  @Test
  @DisplayName("El estado no distingue mayúsculas y se traduce al filtro booleano del Repository")
  void estadoEnMinusculasSeTraduceAFiltro() {
    // Arrange
    when(repository.listarPorRevisado(true)).thenReturn(List.of());

    // Act
    service.listarPorEstado(" revisado ");

    // Assert
    verify(repository).listarPorRevisado(true);
    verify(repository, never()).listarTodos();
  }

  @Test
  @DisplayName("Sin estado se listan todos los pedidos")
  void sinEstadoListaTodos() {
    // Arrange
    when(repository.listarTodos()).thenReturn(List.of());

    // Act
    service.listarPorEstado(null);

    // Assert
    verify(repository).listarTodos();
    verify(repository, never()).listarPorRevisado(anyBoolean());
  }
}
