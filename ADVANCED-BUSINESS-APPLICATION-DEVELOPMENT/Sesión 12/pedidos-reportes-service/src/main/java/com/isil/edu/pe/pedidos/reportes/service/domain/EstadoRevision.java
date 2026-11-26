package com.isil.edu.pe.pedidos.reportes.service.domain;

import com.isil.edu.pe.pedidos.reportes.exception.ParametroInvalidoException;
import java.util.Locale;

/**
 * PA4 - Estados de revisión aceptados por {@code GET /api/v1/pedidos/revisiones}.
 */
public enum EstadoRevision {
  PENDIENTE(false),
  REVISADO(true);

  private final boolean revisado;

  EstadoRevision(boolean revisado) {
    this.revisado = revisado;
  }

  public boolean revisado() {
    return revisado;
  }

  public static EstadoRevision de(boolean revisado) {
    return revisado ? REVISADO : PENDIENTE;
  }

  /**
   * Convierte el parámetro HTTP. {@code null} o vacío significa "sin filtro".
   *
   * @throws ParametroInvalidoException si el valor no es PENDIENTE ni REVISADO
   */
  public static EstadoRevision desdeParametro(String valor) {
    if (valor == null || valor.isBlank()) {
      return null;
    }
    try {
      return EstadoRevision.valueOf(valor.trim().toUpperCase(Locale.ROOT));
    } catch (IllegalArgumentException e) {
      throw new ParametroInvalidoException(
          "El parámetro estado debe ser PENDIENTE o REVISADO; se recibió '" + valor.trim() + "'.");
    }
  }
}
