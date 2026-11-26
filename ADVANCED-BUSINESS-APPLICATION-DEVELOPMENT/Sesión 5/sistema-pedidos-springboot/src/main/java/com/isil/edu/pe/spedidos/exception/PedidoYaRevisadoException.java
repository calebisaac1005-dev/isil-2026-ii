package com.isil.edu.pe.spedidos.exception;

/**
 * PA4 - El pedido ya tiene una revisión confirmada (se presenta como HTTP 409).
 */
public class PedidoYaRevisadoException extends PedidoException {

  public PedidoYaRevisadoException(long pedidoId) {
    super("El pedido " + pedidoId + " ya fue revisado; no se permite una segunda revisión.");
  }
}
