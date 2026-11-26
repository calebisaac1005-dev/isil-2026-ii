package com.isil.edu.pe.spedidos.client.reportes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withBadRequest;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.isil.edu.pe.spedidos.client.reportes.dto.EstadisticaRevisionResponse;
import com.isil.edu.pe.spedidos.client.reportes.dto.PedidoRevisionResponse;
import com.isil.edu.pe.spedidos.config.PedidoReporteHttpConfig;
import java.io.IOException;
import java.math.BigDecimal;
import java.net.ServerSocket;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

/**
 * PA4 - Contrato y manejo de errores del cliente HTTP hacia pedidos-reportes-service.
 * Pruebas unitarias sin contexto Spring (JUnit 5 + MockRestServiceServer).
 */
class PedidoReporteRestClientRevisionTest {

  private static final String BASE_URL = "http://localhost:8083/pedidos-reportes-service/api/v1/pedidos";

  private MockRestServiceServer server;
  private PedidoReporteRestClient client;

  @BeforeEach
  void setUp() {
    RestClient.Builder builder = RestClient.builder();
    server = MockRestServiceServer.bindTo(builder).build();
    client = new PedidoReporteRestClient(builder.build(), BASE_URL);
  }

  @Test
  @DisplayName("Consume /revisiones?estado=REVISADO y mapea el JSON a DTO de transporte")
  void listarRevisionesMapeaJsonADto() {
    // Arrange
    String json = """
        [{"id":7,"cliente":"Ana Torres","productoCodigo":"LAP-001","productoNombre":"Laptop",
          "cantidad":1,"total":2500.00,"fecha":"2026-11-26T10:00:00","revisado":true,
          "estado":"REVISADO","observacion":"Verificado","fechaRevision":"2026-11-26T11:30:00"}]
        """;
    server.expect(requestTo(BASE_URL + "/revisiones?estado=REVISADO"))
        .andExpect(method(HttpMethod.GET))
        .andRespond(withSuccess(json, MediaType.APPLICATION_JSON));

    // Act
    List<PedidoRevisionResponse> pedidos = client.listarRevisiones("REVISADO");

    // Assert
    server.verify();
    assertEquals(1, pedidos.size());
    PedidoRevisionResponse pedido = pedidos.get(0);
    assertEquals(7L, pedido.id());
    assertTrue(pedido.revisado());
    assertEquals("Verificado", pedido.observacion());
    assertEquals(0, new BigDecimal("2500.00").compareTo(pedido.total()));
    assertEquals(11, pedido.fechaRevision().getHour());
  }

  @Test
  @DisplayName("Consume /estadisticas/revisiones y lee los cuatro campos del DTO")
  void obtenerEstadisticasMapeaDto() {
    // Arrange
    server.expect(requestTo(BASE_URL + "/estadisticas/revisiones"))
        .andRespond(withSuccess(
            "{\"totalPedidos\":4,\"totalRevisados\":1,\"totalPendientes\":3,\"porcentajeRevisado\":25.00}",
            MediaType.APPLICATION_JSON));

    // Act
    EstadisticaRevisionResponse estadisticas = client.obtenerEstadisticasRevision();

    // Assert
    assertEquals(4, estadisticas.totalPedidos());
    assertEquals(1, estadisticas.totalRevisados());
    assertEquals(3, estadisticas.totalPendientes());
    assertEquals(0, new BigDecimal("25.00").compareTo(estadisticas.porcentajeRevisado()));
  }

  @Test
  @DisplayName("Un 5xx del servicio remoto se traduce a PedidoReporteNoDisponibleException sin detalle técnico")
  void error5xxSeTraduceARespuestaControlada() {
    // Arrange
    server.expect(requestTo(BASE_URL + "/estadisticas/revisiones"))
        .andRespond(withServerError().body("java.sql.SQLException: stack trace interno"));

    // Act
    PedidoReporteNoDisponibleException error = assertThrows(PedidoReporteNoDisponibleException.class,
        () -> client.obtenerEstadisticasRevision());

    // Assert
    assertEquals("pedidos-reportes-service no está disponible. Verifique que se ejecute en el puerto 8083.",
        error.getMessage());
    assertFalse(error.getMessage().contains("SQLException"));
  }

  @Test
  @DisplayName("Un 400 del servicio remoto se traduce a PedidoReporteSolicitudInvalidaException")
  void error4xxSeTraduceASolicitudInvalida() {
    // Arrange
    server.expect(requestTo(BASE_URL + "/revisiones?estado=XYZ"))
        .andRespond(withBadRequest());

    // Act
    PedidoReporteSolicitudInvalidaException error = assertThrows(
        PedidoReporteSolicitudInvalidaException.class, () -> client.listarRevisiones("XYZ"));

    // Assert
    assertTrue(error.getMessage().contains("HTTP 400"));
  }

  @Test
  @DisplayName("Conexión rechazada (8083 detenido) se traduce a PedidoReporteNoDisponibleException")
  void conexionRechazadaSeTraduceANoDisponible() throws IOException {
    // Arrange: se reserva un puerto libre y se cierra para garantizar "connection refused"
    int puertoCerrado;
    try (ServerSocket socket = new ServerSocket(0)) {
      puertoCerrado = socket.getLocalPort();
    }
    RestClient restClientReal = new PedidoReporteHttpConfig().pedidoReporteHttpClient(500, 500);
    PedidoReporteRestClient clientSinServicio = new PedidoReporteRestClient(
        restClientReal, "http://localhost:" + puertoCerrado + "/pedidos-reportes-service/api/v1/pedidos");

    // Act
    PedidoReporteNoDisponibleException error = assertThrows(PedidoReporteNoDisponibleException.class,
        () -> clientSinServicio.listarRevisiones(null));

    // Assert
    assertTrue(error.getMessage().contains("puerto 8083"));
  }

  @Test
  @DisplayName("Timeout de lectura (servicio colgado) se traduce a PedidoReporteNoDisponibleException")
  void timeoutDeLecturaSeTraduceANoDisponible() throws IOException {
    // Arrange: socket que acepta la conexión pero nunca responde
    try (ServerSocket servidorColgado = new ServerSocket(0)) {
      RestClient restClientReal = new PedidoReporteHttpConfig().pedidoReporteHttpClient(500, 300);
      PedidoReporteRestClient clientLento = new PedidoReporteRestClient(restClientReal,
          "http://localhost:" + servidorColgado.getLocalPort() + "/pedidos-reportes-service/api/v1/pedidos");

      // Act
      PedidoReporteNoDisponibleException error = assertThrows(PedidoReporteNoDisponibleException.class,
          clientLento::obtenerEstadisticasRevision);

      // Assert
      assertTrue(error.getMessage().startsWith("pedidos-reportes-service no está disponible"));
      assertFalse(error.getMessage().contains("SocketTimeoutException"));
    }
  }
}
