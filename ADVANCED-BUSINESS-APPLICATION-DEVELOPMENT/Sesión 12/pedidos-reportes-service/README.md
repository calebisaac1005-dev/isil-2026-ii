# pedidos-reportes-service · PA4

Servicio REST de solo lectura (Spring Boot 4.1, Spring JDBC, MySQL) que publica el estado de revisión de los pedidos.
Estudiante: Caleb Isaac Sotomayor Castillo · NRC 4622. Detalle completo en el [README de la raíz](../../../README.md).

## Ejecución

```bash
# requiere pedidosdb con database/pa4_revision_pedidos.sql (crea el usuario spedidos_reportes)
mvn spring-boot:run      # http://localhost:8083/pedidos-reportes-service
mvn test                 # 13 pruebas (H2, perfil test), no requiere MySQL
```

Variables: `DB_URL`, `DB_USERNAME` (por defecto `spedidos_reportes`), `DB_PASSWORD`.

## Recursos nuevos (PA4)

| Método y ruta | Respuesta |
|---|---|
| `GET /api/v1/pedidos/revisiones?estado=PENDIENTE\|REVISADO` | 200 JSON (lista). Sin `estado` lista todos. `observacion` y `fechaRevision` solo si está revisado. Estado inválido: 400 `application/problem+json` |
| `GET /api/v1/pedidos/estadisticas/revisiones` | 200 JSON `{totalPedidos, totalRevisados, totalPendientes, porcentajeRevisado}` |

Capas: `PedidoRevisionReporteController` → `PedidoRevisionReporteServiceImpl` (valida estado, calcula porcentaje) → `PedidoRevisionReporteJdbcRepository` (NamedParameterJdbcTemplate, `LEFT JOIN`, `SUM(CASE ...)`). Errores en `ApiExceptionHandler` (400 y 503).

Pruebas nuevas: `PedidoRevisionReporteJdbcRepositoryTest` (3), `PedidoRevisionReporteServiceImplTest` (5), `PedidoRevisionReporteControllerTest` (4).
