package com.isil.edu.pe.spedidos.client.reportes;

/**
 * PA4 - pedidos-reportes-service rechazó la solicitud con un 4xx
 * (por ejemplo, un estado de revisión inválido).
 */
public class PedidoReporteSolicitudInvalidaException extends RuntimeException {

  public PedidoReporteSolicitudInvalidaException(String message, Throwable cause) {
    super(message, cause);
  }
}
