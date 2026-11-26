package com.isil.edu.pe.pedidos.reportes.repository;

import com.isil.edu.pe.pedidos.reportes.repository.projection.EstadisticaRevisionProjection;
import com.isil.edu.pe.pedidos.reportes.service.domain.PedidoRevision;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

/**
 * PA4 - Consultas Spring JDBC de solo lectura sobre el estado de revisión.
 *
 * <p>Todas las consultas usan parámetros con nombre; el estado recibido por
 * HTTP nunca se concatena en el SQL.</p>
 */
@Repository
public class PedidoRevisionReporteJdbcRepository {

  private static final String SELECT_REVISIONES = """
      SELECT p.id, p.cliente, p.producto_codigo, p.producto_nombre, p.cantidad,
             p.total, p.fecha, p.revisado, r.observacion, r.fecha_revision
      FROM pedido p
      LEFT JOIN pedido_revision r ON r.pedido_id = p.id
      """;

  private static final RowMapper<PedidoRevision> PEDIDO_REVISION_MAPPER =
      PedidoRevisionReporteJdbcRepository::mapear;

  private final NamedParameterJdbcTemplate jdbc;

  public PedidoRevisionReporteJdbcRepository(NamedParameterJdbcTemplate jdbc) {
    this.jdbc = jdbc;
  }

  /** Lista todos los pedidos con su estado de revisión. */
  public List<PedidoRevision> listarTodos() {
    return jdbc.query(SELECT_REVISIONES + " ORDER BY p.id DESC", PEDIDO_REVISION_MAPPER);
  }

  /** Lista los pedidos filtrados por {@code pedido.revisado}. */
  public List<PedidoRevision> listarPorRevisado(boolean revisado) {
    String sql = SELECT_REVISIONES + " WHERE p.revisado = :revisado ORDER BY p.id DESC";
    return jdbc.query(sql, new MapSqlParameterSource("revisado", revisado), PEDIDO_REVISION_MAPPER);
  }

  /** Cuenta total, revisados y pendientes en una sola consulta agregada. */
  public EstadisticaRevisionProjection obtenerEstadisticas() {
    String sql = """
        SELECT COUNT(*) AS total_pedidos,
               COALESCE(SUM(CASE WHEN revisado = TRUE THEN 1 ELSE 0 END), 0) AS total_revisados,
               COALESCE(SUM(CASE WHEN revisado = FALSE THEN 1 ELSE 0 END), 0) AS total_pendientes
        FROM pedido
        """;
    return jdbc.queryForObject(sql, new MapSqlParameterSource(), (rs, rowNum) ->
        new EstadisticaRevisionProjection(
            rs.getLong("total_pedidos"),
            rs.getLong("total_revisados"),
            rs.getLong("total_pendientes")));
  }

  private static PedidoRevision mapear(ResultSet rs, int rowNum) throws SQLException {
    return new PedidoRevision(
        rs.getLong("id"),
        rs.getString("cliente"),
        rs.getString("producto_codigo"),
        rs.getString("producto_nombre"),
        rs.getInt("cantidad"),
        rs.getBigDecimal("total"),
        aFecha(rs.getTimestamp("fecha")),
        rs.getBoolean("revisado"),
        rs.getString("observacion"),
        aFecha(rs.getTimestamp("fecha_revision")));
  }

  private static LocalDateTime aFecha(Timestamp timestamp) {
    return timestamp == null ? null : timestamp.toLocalDateTime();
  }
}
