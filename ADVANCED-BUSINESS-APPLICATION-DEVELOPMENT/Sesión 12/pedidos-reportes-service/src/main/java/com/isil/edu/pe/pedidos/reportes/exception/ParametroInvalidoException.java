package com.isil.edu.pe.pedidos.reportes.exception;

/**
 * PA4 - Parámetro de consulta inválido (HTTP 400).
 */
public class ParametroInvalidoException extends RuntimeException {

  public ParametroInvalidoException(String message) {
    super(message);
  }
}
