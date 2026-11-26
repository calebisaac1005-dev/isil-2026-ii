package com.isil.edu.pe.pedidos.reportes.controller;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

/**
 * PA4 - Contrato REST de los dos recursos nuevos (Controller -> Service -> JDBC -> H2).
 */
@SpringBootTest
@ActiveProfiles("test")
class PedidoRevisionReporteControllerTest {

  @Autowired
  private WebApplicationContext context;

  private MockMvc mockMvc;

  @BeforeEach
  void setUp() {
    mockMvc = MockMvcBuilders.webAppContextSetup(context).build();
  }

  @Test
  @DisplayName("GET /revisiones?estado=REVISADO -> 200 JSON con observación y fechaRevision")
  void revisionesRevisadasIncluyenTrazabilidad() throws Exception {
    // Arrange: datos de src/test/resources/pa4/data.sql (3 pedidos, 1 revisado)
    var solicitud = get("/api/v1/pedidos/revisiones").param("estado", "REVISADO");

    // Act
    var resultado = mockMvc.perform(solicitud);

    // Assert
    resultado.andExpect(status().isOk())
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
        .andExpect(jsonPath("$", hasSize(1)))
        .andExpect(jsonPath("$[0].id").value(1))
        .andExpect(jsonPath("$[0].estado").value("REVISADO"))
        .andExpect(jsonPath("$[0].revisado").value(true))
        .andExpect(jsonPath("$[0].observacion").value("Conforme con el cliente"))
        .andExpect(jsonPath("$[0].fechaRevision").value("2026-11-23T09:30:00"));
  }

  @Test
  @DisplayName("GET /revisiones?estado=PENDIENTE -> 200 JSON sin campos de revisión")
  void revisionesPendientesOmitenTrazabilidad() throws Exception {
    // Arrange: datos de src/test/resources/pa4/data.sql (3 pedidos, 1 revisado)
    var solicitud = get("/api/v1/pedidos/revisiones").param("estado", "PENDIENTE");

    // Act
    var resultado = mockMvc.perform(solicitud);

    // Assert
    resultado.andExpect(status().isOk())
        .andExpect(jsonPath("$", hasSize(2)))
        .andExpect(jsonPath("$[0].estado").value("PENDIENTE"))
        .andExpect(jsonPath("$[0].observacion").doesNotExist())
        .andExpect(jsonPath("$[0].fechaRevision").doesNotExist());
  }

  @Test
  @DisplayName("GET /revisiones?estado=XYZ -> 400 ProblemDetail comprensible")
  void estadoInvalidoResponde400() throws Exception {
    // Arrange: datos de src/test/resources/pa4/data.sql (3 pedidos, 1 revisado)
    var solicitud = get("/api/v1/pedidos/revisiones").param("estado", "XYZ");

    // Act
    var resultado = mockMvc.perform(solicitud);

    // Assert
    resultado.andExpect(status().isBadRequest())
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
        .andExpect(jsonPath("$.title").value("Parámetro inválido"))
        .andExpect(jsonPath("$.detail")
            .value("El parámetro estado debe ser PENDIENTE o REVISADO; se recibió 'XYZ'."));
  }

  @Test
  @DisplayName("GET /estadisticas/revisiones -> 200 DTO con totales y porcentaje")
  void estadisticasRevisionesDevuelveDto() throws Exception {
    // Arrange: datos de src/test/resources/pa4/data.sql (3 pedidos, 1 revisado)
    var solicitud = get("/api/v1/pedidos/estadisticas/revisiones");

    // Act
    var resultado = mockMvc.perform(solicitud);

    // Assert
    resultado.andExpect(status().isOk())
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
        .andExpect(jsonPath("$.totalPedidos").value(3))
        .andExpect(jsonPath("$.totalRevisados").value(1))
        .andExpect(jsonPath("$.totalPendientes").value(2))
        .andExpect(jsonPath("$.porcentajeRevisado").value(33.33));
  }
}
