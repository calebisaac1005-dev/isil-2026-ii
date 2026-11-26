package com.isil.edu.pe.pedidos.reportes.controller;

import com.isil.edu.pe.pedidos.reportes.controller.dto.EstadisticaRevisionDto;
import com.isil.edu.pe.pedidos.reportes.controller.dto.PedidoRevisionDto;
import com.isil.edu.pe.pedidos.reportes.service.PedidoRevisionReporteService;
import java.util.List;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * PA4 - Recursos REST nuevos del módulo de revisión.
 *
 * <pre>
 * GET /api/v1/pedidos/revisiones?estado=PENDIENTE|REVISADO  -> 200 lista JSON | 400 ProblemDetail
 * GET /api/v1/pedidos/estadisticas/revisiones               -> 200 DTO JSON
 * </pre>
 *
 * <p>El controlador solo traduce entre HTTP y el Service; las consultas y los
 * cálculos están en Repository/Service.</p>
 */
@RestController
@RequestMapping("/api/v1/pedidos")
public class PedidoRevisionReporteController {

  private final PedidoRevisionReporteService revisionService;

  public PedidoRevisionReporteController(PedidoRevisionReporteService revisionService) {
    this.revisionService = revisionService;
  }

  @GetMapping(value = "/revisiones", produces = MediaType.APPLICATION_JSON_VALUE)
  public ResponseEntity<List<PedidoRevisionDto>> listarRevisiones(
      @RequestParam(name = "estado", required = false) String estado) {
    List<PedidoRevisionDto> pedidos = revisionService.listarPorEstado(estado)
        .stream()
        .map(PedidoRevisionDto::from)
        .toList();
    return ResponseEntity.ok(pedidos);
  }

  @GetMapping(value = "/estadisticas/revisiones", produces = MediaType.APPLICATION_JSON_VALUE)
  public ResponseEntity<EstadisticaRevisionDto> obtenerEstadisticasRevision() {
    return ResponseEntity.ok(EstadisticaRevisionDto.from(revisionService.obtenerEstadisticas()));
  }
}
