package com.isil.edu.pe.spedidos.exception;

/**
 * PA4 - Datos de revisión inválidos (se presenta como HTTP 400).
 */
public class RevisionInvalidaException extends PedidoException {

  public RevisionInvalidaException(String message) {
    super(message);
  }
}
