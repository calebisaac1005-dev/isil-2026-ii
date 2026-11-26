package com.isil.edu.pe.spedidos.controller;

import com.isil.edu.pe.spedidos.client.reportes.PedidoReporteClient;
import com.isil.edu.pe.spedidos.client.reportes.PedidoReporteNoDisponibleException;
import com.isil.edu.pe.spedidos.client.reportes.PedidoReporteSolicitudInvalidaException;
import com.isil.edu.pe.spedidos.exception.PedidoNoEncontradoException;
import com.isil.edu.pe.spedidos.exception.PedidoYaRevisadoException;
import com.isil.edu.pe.spedidos.exception.RevisionInvalidaException;
import com.isil.edu.pe.spedidos.service.PedidoRevisionService;
import com.isil.edu.pe.spedidos.service.model.RevisionPedido;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * PA4 - Controlador Spring MVC de supervisión y revisión de pedidos.
 *
 * <pre>
 * GET  /supervision/pedidos              -> PedidoReporteClient -> HTTP -> pedidos-reportes-service
 * POST /supervision/pedidos/{id}/revisar -> PedidoRevisionService -> PedidoRevisionJdbcRepository -> MySQL
 * </pre>
 *
 * <p>El controlador solo recibe parámetros, delega y construye el {@link Model};
 * no ejecuta SQL ni contiene reglas de negocio. El POST aplica
 * Post/Redirect/Get cuando la revisión se confirma; ante un error vuelve a
 * presentar la vista con un estado HTTP coherente (400, 404 o 409).</p>
 */
@Controller
@RequestMapping("/supervision/pedidos")
public class SupervisionPedidoController {

  private static final Logger log = LoggerFactory.getLogger(SupervisionPedidoController.class);
  private static final Set<String> ESTADOS_VALIDOS = Set.of("PENDIENTE", "REVISADO");
  static final String VISTA = "supervision-pedidos";

  private final PedidoRevisionService pedidoRevisionService;
  private final PedidoReporteClient pedidoReporteClient;

  public SupervisionPedidoController(PedidoRevisionService pedidoRevisionService,
      PedidoReporteClient pedidoReporteClient) {
    this.pedidoRevisionService = pedidoRevisionService;
    this.pedidoReporteClient = pedidoReporteClient;
  }

  @GetMapping
  public String supervisar(@RequestParam(name = "estado", required = false) String estado,
      Model model, HttpServletRequest request, HttpServletResponse response) {
    String filtro = normalizarEstado(estado);
    if (filtro == null && estado != null && !estado.isBlank()) {
      response.setStatus(HttpStatus.BAD_REQUEST.value());
      model.addAttribute("error", "El estado debe ser PENDIENTE o REVISADO.");
    }
    cargarVista(model, filtro, request, response);
    return VISTA;
  }

  @PostMapping("/{id}/revisar")
  public String revisar(@PathVariable("id") String id,
      @RequestParam(name = "observacion", defaultValue = "") String observacion,
      Model model, HttpServletRequest request, HttpServletResponse response,
      RedirectAttributes redirectAttributes) {
    try {
      long pedidoId = Long.parseLong(id.trim());
      RevisionPedido revision = pedidoRevisionService.revisarPedido(pedidoId, observacion);

      // PRG: POST confirmado -> redirect -> GET de la supervisión.
      redirectAttributes.addFlashAttribute("mensaje",
          "Pedido " + revision.pedidoId() + " revisado correctamente (revisión " + revision.id() + ").");
      return "redirect:/supervision/pedidos";
    } catch (NumberFormatException e) {
      return mostrarError(model, request, response, HttpStatus.BAD_REQUEST,
          "El identificador del pedido es inválido.", id, observacion);
    } catch (RevisionInvalidaException e) {
      return mostrarError(model, request, response, HttpStatus.BAD_REQUEST, e.getMessage(), id, observacion);
    } catch (PedidoNoEncontradoException e) {
      return mostrarError(model, request, response, HttpStatus.NOT_FOUND, e.getMessage(), id, observacion);
    } catch (PedidoYaRevisadoException e) {
      return mostrarError(model, request, response, HttpStatus.CONFLICT, e.getMessage(), id, observacion);
    } catch (DataAccessException e) {
      log.error("Error de base de datos al revisar el pedido {}.", id, e);
      return mostrarError(model, request, response, HttpStatus.INTERNAL_SERVER_ERROR,
          "No se pudo registrar la revisión. No se guardaron cambios.", id, observacion);
    }
  }

  private String mostrarError(Model model, HttpServletRequest request, HttpServletResponse response,
      HttpStatus status, String mensaje, String pedidoId, String observacion) {
    response.setStatus(status.value());
    model.addAttribute("error", mensaje);
    model.addAttribute("pedidoIdIngresado", pedidoId);
    model.addAttribute("observacionIngresada", observacion);
    cargarVista(model, null, request, response);
    return VISTA;
  }

  /**
   * Obtiene listado y estadísticas desde pedidos-reportes-service mediante el
   * cliente HTTP. Si el servicio no responde, la vista se presenta con un aviso
   * controlado (503) y sin trazas técnicas; la base local no se modifica.
   */
  private void cargarVista(Model model, String filtro, HttpServletRequest request,
      HttpServletResponse response) {
    model.addAttribute("estado", filtro == null ? "" : filtro);
    model.addAttribute("puedeRevisar", request.isUserInRole("OPERADOR"));
    try {
      model.addAttribute("pedidos", pedidoReporteClient.listarRevisiones(filtro));
      model.addAttribute("estadisticas", pedidoReporteClient.obtenerEstadisticasRevision());
      model.addAttribute("servicioDisponible", true);
    } catch (PedidoReporteNoDisponibleException e) {
      model.addAttribute("pedidos", List.of());
      model.addAttribute("servicioDisponible", false);
      model.addAttribute("avisoServicio", e.getMessage());
      if (response.getStatus() < 400) {
        response.setStatus(HttpStatus.SERVICE_UNAVAILABLE.value());
      }
    } catch (PedidoReporteSolicitudInvalidaException e) {
      model.addAttribute("pedidos", List.of());
      model.addAttribute("servicioDisponible", true);
      model.addAttribute("error", e.getMessage());
      if (response.getStatus() < 400) {
        response.setStatus(HttpStatus.BAD_REQUEST.value());
      }
    }
  }

  private String normalizarEstado(String estado) {
    if (estado == null || estado.isBlank()) {
      return null;
    }
    String valor = estado.trim().toUpperCase(Locale.ROOT);
    return ESTADOS_VALIDOS.contains(valor) ? valor : null;
  }
}
