package com.isil.edu.pe.spedidos.client.reportes;

import com.isil.edu.pe.spedidos.client.reportes.dto.EstadisticaRevisionResponse;
import com.isil.edu.pe.spedidos.client.reportes.dto.PedidoReporteResponse;
import com.isil.edu.pe.spedidos.client.reportes.dto.PedidoRevisionResponse;
import com.isil.edu.pe.spedidos.client.reportes.dto.ProductoVendidoResponse;
import com.isil.edu.pe.spedidos.client.reportes.dto.ResumenPedidosResponse;
import java.util.List;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

@Component
public class PedidoReporteRestClient implements PedidoReporteClient {

  private static final Logger log = LoggerFactory.getLogger(PedidoReporteRestClient.class);

  private final RestClient restClient;
  private final String baseUrl;

  public PedidoReporteRestClient(
      @Qualifier("pedidoReporteHttpClient") RestClient restClient,
      @Value("${pedido-reportes.api.base-url}") String baseUrl) {
    this.restClient = restClient;
    this.baseUrl = baseUrl;
  }

  @Override
  public ResumenPedidosResponse obtenerResumen() {
    try {
      ResumenPedidosResponse response = restClient.get()
          .uri(baseUrl + "/estadisticas/resumen")
          .accept(MediaType.APPLICATION_JSON)
          .retrieve()
          .body(ResumenPedidosResponse.class);
      if (response == null) {
        throw new PedidoReporteNoDisponibleException("El servicio de reportes devolvió una respuesta vacía", null);
      }
      return response;
    } catch (RestClientResponseException | ResourceAccessException e) {
      throw noDisponible(e);
    }
  }

  @Override
  public List<PedidoReporteResponse> buscarPorCliente(String cliente) {
    if (cliente == null || cliente.isBlank()) {
      return List.of();
    }
    try {
      List<PedidoReporteResponse> response = restClient.get()
          .uri(baseUrl + "?cliente={cliente}", cliente.trim())
          .accept(MediaType.APPLICATION_JSON)
          .retrieve()
          .body(new ParameterizedTypeReference<List<PedidoReporteResponse>>() { });
      return response == null ? List.of() : response;
    } catch (RestClientResponseException | ResourceAccessException e) {
      throw noDisponible(e);
    }
  }

  @Override
  public List<ProductoVendidoResponse> listarProductosMasVendidos() {
    try {
      List<ProductoVendidoResponse> response = restClient.get()
          .uri(baseUrl + "/estadisticas/productos")
          .accept(MediaType.APPLICATION_JSON)
          .retrieve()
          .body(new ParameterizedTypeReference<List<ProductoVendidoResponse>>() { });
      return response == null ? List.of() : response;
    } catch (RestClientResponseException | ResourceAccessException e) {
      throw noDisponible(e);
    }
  }

  /**
   * PA4 - Lista pedidos con su estado de revisión desde pedidos-reportes-service.
   * Un 4xx se traduce a {@link PedidoReporteSolicitudInvalidaException}; timeout,
   * conexión rechazada, 5xx o una respuesta ilegible se traducen a
   * {@link PedidoReporteNoDisponibleException}. La traza técnica solo se registra
   * en el log, nunca se muestra al usuario.
   */
  @Override
  public List<PedidoRevisionResponse> listarRevisiones(String estado) {
    try {
      RestClient.RequestHeadersSpec<?> request = (estado == null || estado.isBlank())
          ? restClient.get().uri(baseUrl + "/revisiones")
          : restClient.get().uri(baseUrl + "/revisiones?estado={estado}", estado.trim());
      List<PedidoRevisionResponse> response = request
          .accept(MediaType.APPLICATION_JSON)
          .retrieve()
          .body(new ParameterizedTypeReference<List<PedidoRevisionResponse>>() { });
      return response == null ? List.of() : response;
    } catch (RestClientResponseException e) {
      throw traducirRespuestaError(e);
    } catch (RestClientException e) {
      throw noDisponible(e);
    }
  }

  /**
   * PA4 - Obtiene totalPedidos, totalRevisados, totalPendientes y porcentajeRevisado.
   */
  @Override
  public EstadisticaRevisionResponse obtenerEstadisticasRevision() {
    try {
      EstadisticaRevisionResponse response = restClient.get()
          .uri(baseUrl + "/estadisticas/revisiones")
          .accept(MediaType.APPLICATION_JSON)
          .retrieve()
          .body(EstadisticaRevisionResponse.class);
      if (response == null) {
        throw new PedidoReporteNoDisponibleException("El servicio de reportes devolvió una respuesta vacía", null);
      }
      return response;
    } catch (RestClientResponseException e) {
      throw traducirRespuestaError(e);
    } catch (RestClientException e) {
      throw noDisponible(e);
    }
  }

  private RuntimeException traducirRespuestaError(RestClientResponseException e) {
    if (e.getStatusCode().is4xxClientError()) {
      log.warn("pedidos-reportes-service rechazó la solicitud: HTTP {}", e.getStatusCode().value());
      return new PedidoReporteSolicitudInvalidaException(
          "La consulta enviada al servicio de reportes no es válida (HTTP " + e.getStatusCode().value() + ").", e);
    }
    return noDisponible(e);
  }

  private PedidoReporteNoDisponibleException noDisponible(Exception e) {
    log.warn("pedidos-reportes-service no disponible: {}", e.getClass().getSimpleName());
    return new PedidoReporteNoDisponibleException(
        "pedidos-reportes-service no está disponible. Verifique que se ejecute en el puerto 8083.", e);
  }
}
