package com.isil.edu.pe.spedidos.controller;

import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import com.isil.edu.pe.spedidos.client.reportes.PedidoReporteClient;
import com.isil.edu.pe.spedidos.client.reportes.PedidoReporteNoDisponibleException;
import com.isil.edu.pe.spedidos.client.reportes.dto.EstadisticaRevisionResponse;
import com.isil.edu.pe.spedidos.client.reportes.dto.PedidoRevisionResponse;
import com.isil.edu.pe.spedidos.exception.PedidoYaRevisadoException;
import com.isil.edu.pe.spedidos.service.PedidoRevisionService;
import com.isil.edu.pe.spedidos.service.model.RevisionPedido;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

/**
 * PA4 - Integración Spring MVC + Spring Security del módulo de supervisión.
 * Service y cliente HTTP se aíslan con Mockito.
 */
@SpringBootTest
@ActiveProfiles("test")
class SupervisionPedidoControllerTest {

  @Autowired
  private WebApplicationContext context;

  @MockitoBean
  private PedidoRevisionService pedidoRevisionService;

  @MockitoBean
  private PedidoReporteClient pedidoReporteClient;

  private MockMvc mockMvc;

  @BeforeEach
  void setUp() {
    mockMvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
  }

  @Test
  @DisplayName("GET /supervision/pedidos construye el Model con datos obtenidos del cliente HTTP")
  void supervisionMuestraDatosDelServicioDeReportes() throws Exception {
    // Arrange
    when(pedidoReporteClient.listarRevisiones(null)).thenReturn(List.of(pedidoPendiente()));
    when(pedidoReporteClient.obtenerEstadisticasRevision())
        .thenReturn(new EstadisticaRevisionResponse(1, 0, 1, new BigDecimal("0.00")));

    // Act
    var resultado = mockMvc.perform(get("/supervision/pedidos").with(user("consulta").roles("CONSULTA")));

    // Assert
    resultado.andExpect(status().isOk())
        .andExpect(view().name("supervision-pedidos"))
        .andExpect(model().attribute("servicioDisponible", true))
        .andExpect(model().attribute("puedeRevisar", false))
        .andExpect(model().attributeExists("pedidos", "estadisticas"));
  }

  @Test
  @DisplayName("POST revisar con CSRF delega en el Service y aplica Post/Redirect/Get")
  void revisarAplicaPrg() throws Exception {
    // Arrange
    when(pedidoRevisionService.revisarPedido(5L, "Conforme"))
        .thenReturn(new RevisionPedido(1L, 5L, "Conforme", LocalDateTime.now()));

    // Act
    var resultado = mockMvc.perform(post("/supervision/pedidos/5/revisar")
        .param("observacion", "Conforme")
        .with(user("operador").roles("OPERADOR"))
        .with(csrf()));

    // Assert
    resultado.andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl("/supervision/pedidos"))
        .andExpect(flash().attribute("mensaje", "Pedido 5 revisado correctamente (revisión 1)."));
    verify(pedidoRevisionService).revisarPedido(5L, "Conforme");
  }

  @Test
  @DisplayName("POST revisar sin token CSRF es rechazado con 403 y no llega al Service")
  void revisarSinCsrfEsRechazado() throws Exception {
    // Arrange: usuario OPERADOR válido, pero la solicitud no incluye el token CSRF
    var solicitud = post("/supervision/pedidos/5/revisar")
        .param("observacion", "Conforme")
        .with(user("operador").roles("OPERADOR"));

    // Act
    var resultado = mockMvc.perform(solicitud);

    // Assert
    resultado.andExpect(status().isForbidden());
    verifyNoInteractions(pedidoRevisionService);
  }

  @Test
  @DisplayName("El rol CONSULTA no puede revisar pedidos (403)")
  void consultaNoPuedeRevisar() throws Exception {
    // Arrange: rol CONSULTA con token CSRF válido
    var solicitud = post("/supervision/pedidos/5/revisar")
        .param("observacion", "Conforme")
        .with(user("consulta").roles("CONSULTA"))
        .with(csrf());

    // Act
    var resultado = mockMvc.perform(solicitud);

    // Assert
    resultado.andExpect(status().isForbidden());
    verifyNoInteractions(pedidoRevisionService);
  }

  @Test
  @DisplayName("Revisión duplicada responde 409 con mensaje comprensible")
  void revisionDuplicadaResponde409() throws Exception {
    // Arrange
    when(pedidoRevisionService.revisarPedido(anyLong(), anyString()))
        .thenThrow(new PedidoYaRevisadoException(5L));
    when(pedidoReporteClient.listarRevisiones(null)).thenReturn(List.of());
    when(pedidoReporteClient.obtenerEstadisticasRevision())
        .thenReturn(new EstadisticaRevisionResponse(1, 1, 0, new BigDecimal("100.00")));

    // Act
    var resultado = mockMvc.perform(post("/supervision/pedidos/5/revisar")
        .param("observacion", "Otra vez")
        .with(user("operador").roles("OPERADOR"))
        .with(csrf()));

    // Assert
    resultado.andExpect(status().isConflict())
        .andExpect(view().name("supervision-pedidos"))
        .andExpect(model().attribute("error",
            "El pedido 5 ya fue revisado; no se permite una segunda revisión."));
  }

  @Test
  @DisplayName("Con pedidos-reportes-service caído la vista responde 503 controlado, sin traza técnica")
  void servicioDeReportesCaidoResponde503Controlado() throws Exception {
    // Arrange
    when(pedidoReporteClient.listarRevisiones(null)).thenThrow(new PedidoReporteNoDisponibleException(
        "pedidos-reportes-service no está disponible. Verifique que se ejecute en el puerto 8083.",
        new java.net.ConnectException("Connection refused")));

    // Act
    var resultado = mockMvc.perform(get("/supervision/pedidos").with(user("operador").roles("OPERADOR")));

    // Assert
    resultado.andExpect(status().isServiceUnavailable())
        .andExpect(view().name("supervision-pedidos"))
        .andExpect(model().attribute("servicioDisponible", false))
        .andExpect(model().attribute("avisoServicio",
            "pedidos-reportes-service no está disponible. Verifique que se ejecute en el puerto 8083."));
    verifyNoInteractions(pedidoRevisionService);
  }

  private PedidoRevisionResponse pedidoPendiente() {
    return new PedidoRevisionResponse(5L, "Ana Torres", "LAP-001", "Laptop", 1,
        new BigDecimal("2500.00"), LocalDateTime.now(), false, "PENDIENTE", null, null);
  }
}
