package com.isil.edu.pe.spedidos.repository;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

/**
 * PA4 - Repositorio Spring JDBC del módulo de revisión de pedidos.
 *
 * <p>Ejecuta las dos escrituras de la revisión: la actualización de
 * {@code pedido.revisado} y la inserción en {@code pedido_revision}. Todo el
 * SQL usa parámetros con nombre ({@link NamedParameterJdbcTemplate}); ningún
 * valor ingresado por el usuario se concatena en la sentencia.</p>
 *
 * <p>El repositorio no abre ni confirma transacciones: participa en la
 * transacción iniciada por {@code PedidoRevisionServiceImpl}.</p>
 */
@Repository
public class PedidoRevisionJdbcRepository {

  private final NamedParameterJdbcTemplate jdbc;

  public PedidoRevisionJdbcRepository(NamedParameterJdbcTemplate jdbc) {
    this.jdbc = jdbc;
  }

  /**
   * Lee y bloquea ({@code SELECT ... FOR UPDATE}) el estado de revisión del
   * pedido para que dos revisiones concurrentes del mismo pedido se serialicen.
   *
   * @return el valor de {@code revisado}, o vacío si el pedido no existe
   */
  public Optional<Boolean> bloquearEstadoRevision(long pedidoId) {
    String sql = "SELECT revisado FROM pedido WHERE id = :pedidoId FOR UPDATE";
    List<Boolean> estados = jdbc.queryForList(sql,
        new MapSqlParameterSource("pedidoId", pedidoId), Boolean.class);
    return estados.stream().findFirst();
  }

  /**
   * Escritura 1: marca el pedido como revisado solo si aún estaba pendiente.
   *
   * @return filas afectadas (1 si se marcó; 0 si no existe o ya estaba revisado)
   */
  public int marcarComoRevisado(long pedidoId) {
    String sql = "UPDATE pedido SET revisado = TRUE WHERE id = :pedidoId AND revisado = FALSE";
    return jdbc.update(sql, new MapSqlParameterSource("pedidoId", pedidoId));
  }

  /**
   * Escritura 2: registra la trazabilidad de la revisión.
   *
   * @return identificador generado en {@code pedido_revision}
   */
  public long insertarRevision(long pedidoId, String observacion, LocalDateTime fechaRevision) {
    String sql = """
        INSERT INTO pedido_revision (pedido_id, observacion, fecha_revision)
        VALUES (:pedidoId, :observacion, :fechaRevision)
        """;
    MapSqlParameterSource parametros = new MapSqlParameterSource()
        .addValue("pedidoId", pedidoId)
        .addValue("observacion", observacion)
        .addValue("fechaRevision", Timestamp.valueOf(fechaRevision));
    KeyHolder keyHolder = new GeneratedKeyHolder();
    jdbc.update(sql, parametros, keyHolder, new String[] {"id"});
    Number id = keyHolder.getKey();
    return id == null ? 0L : id.longValue();
  }
}
