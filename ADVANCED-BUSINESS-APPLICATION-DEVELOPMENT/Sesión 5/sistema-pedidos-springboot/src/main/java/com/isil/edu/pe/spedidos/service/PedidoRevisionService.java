package com.isil.edu.pe.spedidos.service;

import com.isil.edu.pe.spedidos.service.model.RevisionPedido;

/**
 * PA4 - Contrato de negocio para la revisión de pedidos.
 */
public interface PedidoRevisionService {

  /**
   * Marca el pedido como revisado y registra su trazabilidad en una única
   * transacción local. Ambas escrituras se confirman juntas o se revierten juntas.
   *
   * @throws com.isil.edu.pe.spedidos.exception.RevisionInvalidaException datos inválidos
   * @throws com.isil.edu.pe.spedidos.exception.PedidoNoEncontradoException el pedido no existe
   * @throws com.isil.edu.pe.spedidos.exception.PedidoYaRevisadoException el pedido ya fue revisado
   */
  RevisionPedido revisarPedido(long pedidoId, String observacion);
}
