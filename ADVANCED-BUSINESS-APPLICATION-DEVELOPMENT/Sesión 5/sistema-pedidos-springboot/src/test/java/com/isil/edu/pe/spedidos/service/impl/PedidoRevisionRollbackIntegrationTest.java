package com.isil.edu.pe.spedidos.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.verify;

import com.isil.edu.pe.spedidos.entity.Pedido;
import com.isil.edu.pe.spedidos.exception.PedidoYaRevisadoException;
import com.isil.edu.pe.spedidos.repository.PedidoRepository;
import com.isil.edu.pe.spedidos.repository.PedidoRevisionJdbcRepository;
import com.isil.edu.pe.spedidos.service.PedidoRevisionService;
import java.math.BigDecimal;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.context.jdbc.Sql;

/**
 * PA4 - Caso 4: rollback real de la transacción de revisión.
 *
 * <p>El UPDATE de {@code pedido} se ejecuta realmente en H2 y luego falla el
 * INSERT de {@code pedido_revision}. Se verifica que {@code revisado} conserve
 * su valor anterior y que no quede una revisión confirmada.</p>
 */
@SpringBootTest
@ActiveProfiles("test")
@Sql(scripts = "classpath:pa4/schema-revision-h2.sql", executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD)
@Sql(scripts = "classpath:pa4/limpiar-revision-h2.sql", executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD)
class PedidoRevisionRollbackIntegrationTest {

  @Autowired
  private PedidoRevisionService pedidoRevisionService;

  @MockitoSpyBean
  private PedidoRevisionJdbcRepository revisionRepository;

  @Autowired
  private PedidoRepository pedidoRepository;

  @Autowired
  private JdbcTemplate jdbcTemplate;

  @AfterEach
  void restaurarSpy() {
    reset(revisionRepository);
  }

  @Test
  @DisplayName("Rollback: si falla el INSERT de pedido_revision después del UPDATE, revisado vuelve a false")
  void fallaEnInsertDespuesDelUpdateRevierteAmbasEscrituras() {
    // Arrange
    long pedidoId = crearPedidoPendiente();
    doThrow(new DataIntegrityViolationException("Fallo simulado al insertar pedido_revision"))
        .when(revisionRepository).insertarRevision(anyLong(), anyString(), any());

    // Act
    assertThrows(DataIntegrityViolationException.class,
        () -> pedidoRevisionService.revisarPedido(pedidoId, "Observación válida"));

    // Assert: el UPDATE sí se ejecutó dentro de la transacción...
    verify(revisionRepository).marcarComoRevisado(pedidoId);
    // ...pero fue revertido junto con el INSERT fallido.
    assertFalse(consultarRevisado(pedidoId));
    assertEquals(0, contarRevisiones(pedidoId));
  }

  @Test
  @DisplayName("Rollback por restricción real: uk_pedido_revision_pedido rechaza el INSERT y revierte el UPDATE")
  void restriccionUnicaDeLaBaseRevierteElUpdate() {
    // Arrange: dato inconsistente insertado fuera del servicio (pedido pendiente con fila previa)
    long pedidoId = crearPedidoPendiente();
    jdbcTemplate.update(
        "INSERT INTO pedido_revision (pedido_id, observacion, fecha_revision) VALUES (?, ?, CURRENT_TIMESTAMP)",
        pedidoId, "Fila previa");

    // Act
    assertThrows(PedidoYaRevisadoException.class,
        () -> pedidoRevisionService.revisarPedido(pedidoId, "Nueva observación"));

    // Assert
    verify(revisionRepository).marcarComoRevisado(pedidoId);
    assertFalse(consultarRevisado(pedidoId));
    assertEquals(1, contarRevisiones(pedidoId));
  }

  private long crearPedidoPendiente() {
    Pedido pedido = new Pedido("Carlos Perez", "MON-001", "Monitor",
        new BigDecimal("850.00"), 1, new BigDecimal("850.00"));
    return pedidoRepository.saveAndFlush(pedido).getId();
  }

  private boolean consultarRevisado(long pedidoId) {
    return Boolean.TRUE.equals(jdbcTemplate.queryForObject(
        "SELECT revisado FROM pedido WHERE id = ?", Boolean.class, pedidoId));
  }

  private int contarRevisiones(long pedidoId) {
    return jdbcTemplate.queryForObject(
        "SELECT COUNT(*) FROM pedido_revision WHERE pedido_id = ?", Integer.class, pedidoId);
  }
}
