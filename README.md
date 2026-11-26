# isil-2026-ii
DESARROLLO DE APLICACIONES EMPRESARIALES AVANZADO

---

# PA4 · Módulo de revisión y trazabilidad de pedidos

**Estudiante:** Caleb Isaac Sotomayor Castillo · **Curso:** Desarrollo de Aplicaciones Empresariales Avanzado (NRC 4622) · ISIL · 2026-20
**Docente:** Carlos Nole · **Proyecto base:** [carnol1989/isil-2026-ii](https://github.com/carnol1989/isil-2026-ii), rama `feature/sistema-pedidos-servicio-web` · **Repositorio individual:** https://github.com/calebisaac1005-dev/isil-2026-ii · **Rama PA4:** `feature/pa4-sotomayor`

Evolución individual del Sistema de Pedidos: un pedido registrado puede marcarse como **revisado** y su revisión queda registrada en `pedido_revision`. Ambas escrituras se confirman o se revierten juntas en **una transacción local Spring JDBC**. La supervisión se presenta con **Spring MVC + JSP** y obtiene listado y estadísticas desde **dos recursos REST nuevos** de `pedidos-reportes-service`, consumidos con `RestClient`.

![Diagrama de componentes PA4](docs/pa4/arquitectura_pa4_revision.png)

Fuente del diagrama (PlantUML): `ADVANCED-BUSINESS-APPLICATION-DEVELOPMENT/Sesión 5/sistema-pedidos-springboot/src/main/resources/diagram/arquitectura_pa4_revision.puml`.

## 1. Requisitos

| Herramienta | Versión verificada |
|---|---|
| JDK | 21 (Temurin 21.0.12) |
| Maven | 3.9+ (verificado con 3.10.0) |
| Spring Boot | 4.1.1 (ambos proyectos) |
| MySQL | 8.4 (`pedidosdb`) |
| inventario-service | Jakarta EE 11 · WildFly 41 · SQL Server 2022 Express (solo para registrar pedidos) |

## 2. Orden de arranque

1. **MySQL** en `:3306` con la base `pedidosdb` del proyecto base.
2. **Cambios de esquema PA4** (idempotente):
   ```bash
   mysql -u root -p < "ADVANCED-BUSINESS-APPLICATION-DEVELOPMENT/Sesión 5/sistema-pedidos-springboot/database/pa4_revision_pedidos.sql"
   ```
3. **inventario-service** en `:8082` (`Sesión 4/inventario-service`, ver su README): `mvn clean wildfly:run`.
4. **pedidos-reportes-service** en `:8083`:
   ```bash
   cd "ADVANCED-BUSINESS-APPLICATION-DEVELOPMENT/Sesión 12/pedidos-reportes-service" && mvn spring-boot:run
   ```
5. **sistema-pedidos-springboot** en `:8081`:
   ```bash
   cd "ADVANCED-BUSINESS-APPLICATION-DEVELOPMENT/Sesión 5/sistema-pedidos-springboot" && mvn spring-boot:run
   ```
6. Abrir <http://localhost:8081/sistema-pedidos/supervision/pedidos>.

## 3. Variables de entorno

Las credenciales se externalizan; los valores por defecto son **solo de laboratorio**.

| Aplicación | Variable | Valor por defecto (laboratorio) |
|---|---|---|
| sistema-pedidos | `DB_URL` | `jdbc:mysql://localhost:3306/pedidosdb?serverTimezone=America/Lima` |
| sistema-pedidos | `DB_USERNAME` / `DB_PASSWORD` | `spedidos_app` / (ver `application.properties`) |
| sistema-pedidos | `PEDIDOS_OPERADOR_PASSWORD`, `PEDIDOS_CONSULTA_PASSWORD` | contraseñas de los usuarios en memoria |
| pedidos-reportes-service | `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | `spedidos_reportes` (solo `SELECT`, creado por el script PA4) |

## 4. Cambios de esquema (`database/pa4_revision_pedidos.sql`)

- `pedido.revisado BOOLEAN NOT NULL DEFAULT FALSE`.
- `pedido_revision(id, pedido_id, observacion VARCHAR(500), fecha_revision)` con
  `fk_pedido_revision_pedido` (integridad referencial) y `uk_pedido_revision_pedido` (máximo una revisión confirmada por pedido).
- Usuario `spedidos_reportes` con `SELECT` sobre `pedido` y `pedido_revision`.

## 5. Rutas nuevas

| Aplicación | Método y ruta | Rol | Respuesta |
|---|---|---|---|
| sistema-pedidos | `GET /supervision/pedidos?estado=` | OPERADOR, CONSULTA | JSP `supervision-pedidos` · 200, 400 (estado inválido), 503 (reportes caído) |
| sistema-pedidos | `POST /supervision/pedidos/{id}/revisar` (CSRF) | OPERADOR | 302 PRG · 400 validación · 404 inexistente · 409 duplicada |
| pedidos-reportes-service | `GET /api/v1/pedidos/revisiones?estado=PENDIENTE\|REVISADO` | — | 200 JSON · 400 `application/problem+json` |
| pedidos-reportes-service | `GET /api/v1/pedidos/estadisticas/revisiones` | — | 200 JSON |

### JSON de ejemplo

`GET http://localhost:8083/pedidos-reportes-service/api/v1/pedidos/revisiones?estado=REVISADO`
```json
[{"id":9,"cliente":"Caleb Sotomayor","productoCodigo":"MON-001","productoNombre":"Monitor","cantidad":2,
  "total":1700.00,"fecha":"2026-11-26T10:14:00.013077","revisado":true,"estado":"REVISADO",
  "observacion":"Stock y precio verificados con el cliente","fechaRevision":"2026-11-26T10:14:24"}]
```
Los pedidos `PENDIENTE` no incluyen `observacion` ni `fechaRevision`.

`GET .../estadisticas/revisiones`
```json
{"totalPedidos":9,"totalRevisados":2,"totalPendientes":7,"porcentajeRevisado":22.22}
```

`GET .../revisiones?estado=ANULADO` → `400`
```json
{"detail":"El parámetro estado debe ser PENDIENTE o REVISADO; se recibió 'ANULADO'.",
 "instance":"/pedidos-reportes-service/api/v1/pedidos/revisiones","status":400,"title":"Parámetro inválido"}
```

## 6. Usuarios y roles de laboratorio

| Usuario | Rol | Supervisión (GET) | Revisar (POST) |
|---|---|---|---|
| `operador` | OPERADOR | Sí | Sí |
| `consulta` | CONSULTA | Sí | No (403) |

Las contraseñas se configuran con `PEDIDOS_OPERADOR_PASSWORD` y `PEDIDOS_CONSULTA_PASSWORD`.

## 7. Cambios por capa

| Proyecto | Capa | Componente |
|---|---|---|
| sistema-pedidos | Repository JDBC | `PedidoRevisionJdbcRepository`: `SELECT ... FOR UPDATE`, `UPDATE pedido SET revisado = TRUE`, `INSERT INTO pedido_revision` con `NamedParameterJdbcTemplate` |
| sistema-pedidos | Service | `PedidoRevisionService` / `PedidoRevisionServiceImpl` con `@Transactional`; valida `pedidoId > 0` y observación (no vacía, ≤ 500) |
| sistema-pedidos | Excepciones | `RevisionInvalidaException` (400), `PedidoNoEncontradoException` (404), `PedidoYaRevisadoException` (409) |
| sistema-pedidos | MVC | `SupervisionPedidoController` + `supervision-pedidos.jsp` (PRG, CSRF, sin SQL) |
| sistema-pedidos | Cliente HTTP | `PedidoReporteClient` ampliado: `listarRevisiones`, `obtenerEstadisticasRevision`; DTO `PedidoRevisionResponse`, `EstadisticaRevisionResponse` |
| sistema-pedidos | Seguridad | `SecurityConfig`: GET supervisión (OPERADOR, CONSULTA), POST revisar (OPERADOR) |
| reportes | REST | `PedidoRevisionReporteController` + DTO `PedidoRevisionDto`, `EstadisticaRevisionDto` |
| reportes | Service | `PedidoRevisionReporteServiceImpl` (valida estado, calcula `porcentajeRevisado`) |
| reportes | Repository JDBC | `PedidoRevisionReporteJdbcRepository` (`LEFT JOIN`, `COUNT/SUM CASE`) |
| reportes | Errores | `ApiExceptionHandler`: 400 `ParametroInvalidoException`, 503 `DataAccessException` |

## 8. Comandos Maven y pruebas

```bash
cd "ADVANCED-BUSINESS-APPLICATION-DEVELOPMENT/Sesión 5/sistema-pedidos-springboot" && mvn test   # 31 pruebas, 0 fallos
cd "ADVANCED-BUSINESS-APPLICATION-DEVELOPMENT/Sesión 12/pedidos-reportes-service" && mvn test     # 13 pruebas, 0 fallos
```

Pruebas nuevas PA4 (30): `PedidoRevisionServiceIntegrationTest` (4, H2: commit, duplicada, inexistente, validaciones), `PedidoRevisionRollbackIntegrationTest` (2, rollback real), `PedidoReporteRestClientRevisionTest` (6, contrato, 4xx, 5xx, conexión rechazada, timeout), `SupervisionPedidoControllerTest` (6, Model, PRG, CSRF, rol, 409, 503), `PedidoRevisionReporteJdbcRepositoryTest` (3), `PedidoRevisionReporteServiceImplTest` (5, Mockito) y `PedidoRevisionReporteControllerTest` (4, contrato JSON).

Ninguna de las dos suites requiere servicios externos: `sistema-pedidos` usa H2 y aísla `pedidos-reportes-service` con Mockito; `pedidos-reportes-service` usa H2 (perfil `test`).

### Postman

`ADVANCED-BUSINESS-APPLICATION-DEVELOPMENT/Sesión 5/sistema-pedidos-springboot/postman/PA4-revision-pedidos.postman_collection.json` recorre el flujo completo con 18 aserciones: login con CSRF, los dos recursos REST (200 y 400), revisión con PRG (302), duplicada (409), validaciones (400), inexistente (404) y POST sin CSRF (403). Se puede importar en Postman o ejecutar con Newman:

```bash
npx newman run "ADVANCED-BUSINESS-APPLICATION-DEVELOPMENT/Sesión 5/sistema-pedidos-springboot/postman/PA4-revision-pedidos.postman_collection.json"
```

Nota: la colección revisa el último pedido pendiente, por lo que modifica datos de laboratorio.

Evidencias: `docs/pa4/capturas/` (47 capturas reales de navegador, consola, MySQL, Newman y código, numeradas en el orden de los casos) y `docs/pa4/evidencias/` (logs completos de `mvn test` y reporte JSON de Newman). Los casos se reproducen desde PowerShell con `docs/pa4/scripts/pa4-http.ps1` (`Connect-Pa4`, `Invoke-Revision`) o desde Git Bash con `docs/pa4/scripts/casos_pa4.sh 1|2|3|5a|5b`.

## 9. Limitaciones y notas

- El proyecto base incluía pruebas que referencian clases movidas a `pedidos-reportes-service` en la Sesión 12 (`PedidoApiControllerTest`, `PedidoReporteControllerIntegrationTest`, `PedidoReporteJdbcRepositoryTest` y el método `returnOrderSummaryJson...` de `PedidoSecurityIntegrationTest`). Impedían compilar `mvn test`, por lo que se retiraron; no forman parte del conteo PA4.
- `PedidoReporteWebControllerTest` (proyecto base) consumía el servicio real y fallaba si `:8083` no estaba en ejecución; ahora aísla `PedidoReporteClient` con `@MockitoBean` para que `mvn test` sea reproducible.
- `pedido.revisado` se mapea en JPA con `updatable = false`: solo la transacción JDBC de revisión puede cambiarlo.
- En caso de error (400/404/409) el POST vuelve a presentar la vista con el estado HTTP correspondiente, igual que `PedidoController` del proyecto base; PRG se aplica cuando la revisión se confirma.
- El caso 4 (rollback) se demuestra con pruebas de integración sobre H2 en modo MySQL, como indica el enunciado.
- En este equipo, la JVM necesitó `-Djdk.net.unixdomain.tmpdir=C:/Users/Public` (vía `JAVA_TOOL_OPTIONS`) para abrir selectores NIO; `wildfly:run` falló con Maven 3.10, por lo que WildFly se inició con `target/server/bin/standalone.bat -Djboss.socket.binding.port-offset=2 -P config/database.properties`.
- Implementación académica para ejecución local; las contraseñas por defecto son de laboratorio.

## 10. Referencias técnicas

- Spring. (s.f.). *Data access: Transaction management*. https://docs.spring.io/spring-framework/reference/data-access/transaction.html
- Spring. (s.f.). *Data access with JDBC*. https://docs.spring.io/spring-framework/reference/data-access/jdbc.html
- Spring. (s.f.). *REST clients*. https://docs.spring.io/spring-framework/reference/integration/rest-clients.html
- Spring. (s.f.). *Spring Security: Cross Site Request Forgery (CSRF)*. https://docs.spring.io/spring-security/reference/servlet/exploits/csrf.html
