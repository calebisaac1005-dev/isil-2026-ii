package com.isil.edu.pe.spedidos.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.isil.edu.pe.spedidos.entity.Pedido;
import com.isil.edu.pe.spedidos.exception.PedidoNoEncontradoException;
import com.isil.edu.pe.spedidos.exception.PedidoYaRevisadoException;
import com.isil.edu.pe.spedidos.exception.RevisionInvalidaException;
import com.isil.edu.pe.spedidos.repository.PedidoRepository;
import com.isil.edu.pe.spedidos.service.PedidoRevisionService;
import com.isil.edu.pe.spedidos.service.model.RevisionPedido;
import java.math.BigDecimal;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.jdbc.Sql;

/**
 * PA4 - Pruebas de integración (H2) del commit transaccional de la revisión.
 * Cada prueba verifica las dos escrituras directamente en la base de datos.
 */
@SpringBootTest
@ActiveProfiles("test")
@Sql(scripts = "classpath:pa4/schema-revision-h2.sql", executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD)
@Sql(scripts = "classpath:pa4/limpiar-revision-h2.sql", executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD)
class PedidoRevisionServiceIntegrationTest {

  @Autowired
  private PedidoRevisionService pedidoRevisionService;

  @Autowired
  private PedidoRepository pedidoRepository;

  @Autowired
  private JdbcTemplate jdbcTemplate;

  @Test
  @DisplayName("Commit: una revisión válida marca revisado=true y crea exactamente una fila en pedido_revision")
  void commitMarcaPedidoRevisadoYRegistraUnaRevision() {
    // Arrange
    long pedidoId = crearPedidoPendiente();

    // Act
    RevisionPedido revision = pedidoRevisionService.revisarPedido(pedidoId, "  Pedido verificado con el cliente  ");

    // Assert
    assertTrue(revision.id() > 0);
    assertTrue(consultarRevisado(pedidoId));
    assertEquals(1, contarRevisiones(pedidoId));
    assertEquals("Pedido verificado con el cliente", consultarObservacion(pedidoId));
    assertNotNull(revision.fechaRevision());
  }

  @Test
  @DisplayName("Duplicada: la segunda revisión se rechaza sin crear otra fila ni alterar la observación")
  void revisionDuplicadaSeRechazaSinCambios() {
    // Arrange
    long pedidoId = crearPedidoPendiente();
    pedidoRevisionService.revisarPedido(pedidoId, "Primera revisión");

    // Act
    PedidoYaRevisadoException error = assertThrows(PedidoYaRevisadoException.class,
        () -> pedidoRevisionService.revisarPedido(pedidoId, "Segunda revisión"));

    // Assert
    assertTrue(error.getMessage().contains("ya fue revisado"));
    assertEquals(1, contarRevisiones(pedidoId));
    assertEquals("Primera revisión", consultarObservacion(pedidoId));
    assertTrue(consultarRevisado(pedidoId));
  }

  @Test
  @DisplayName("ID inexistente: respuesta controlada y ninguna escritura")
  void pedidoInexistenteNoEscribeNada() {
    // Arrange
    long idInexistente = 999_999L;

    // Act
    assertThrows(PedidoNoEncontradoException.class,
        () -> pedidoRevisionService.revisarPedido(idInexistente, "Observación válida"));

    // Assert
    assertEquals(0, jdbcTemplate.queryForObject("SELECT COUNT(*) FROM pedido_revision", Integer.class));
  }

  @Test
  @DisplayName("Validaciones: pedidoId <= 0 y observación vacía se rechazan sin escrituras parciales")
  void validacionesRechazanSinEscrituras() {
    // Arrange
    long pedidoId = crearPedidoPendiente();

    // Act
    RevisionInvalidaException idInvalido = assertThrows(RevisionInvalidaException.class,
        () -> pedidoRevisionService.revisarPedido(0, "Observación"));
    RevisionInvalidaException observacionVacia = assertThrows(RevisionInvalidaException.class,
        () -> pedidoRevisionService.revisarPedido(pedidoId, "   "));

    // Assert
    assertEquals("El ID del pedido debe ser mayor que cero.", idInvalido.getMessage());
    assertEquals("La observación de la revisión es obligatoria.", observacionVacia.getMessage());
    assertFalse(consultarRevisado(pedidoId));
    assertEquals(0, contarRevisiones(pedidoId));
  }

  private long crearPedidoPendiente() {
    Pedido pedido = new Pedido("Ana Torres", "LAP-001", "Laptop",
        new BigDecimal("2500.00"), 1, new BigDecimal("2500.00"));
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

  private String consultarObservacion(long pedidoId) {
    return jdbcTemplate.queryForObject(
        "SELECT observacion FROM pedido_revision WHERE pedido_id = ?", String.class, pedidoId);
  }
}
