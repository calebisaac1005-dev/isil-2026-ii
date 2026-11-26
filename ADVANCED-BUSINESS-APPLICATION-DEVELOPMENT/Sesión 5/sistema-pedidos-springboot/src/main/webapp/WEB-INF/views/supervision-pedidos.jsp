<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%--
  PA4 - Supervisión y revisión de pedidos.
  La vista solo presenta el Model construido por SupervisionPedidoController:
  no contiene SQL ni reglas de negocio.
--%>
<!doctype html>
<html lang="es">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>Supervisión de Pedidos - ISIL</title>
    <c:url var="cssUrl" value="/assets/css/app.css"/>
    <link rel="stylesheet" href="${cssUrl}">
</head>
<body>
<div class="contenedor">
    <header class="cabecera">
        <div>
            <p class="eyebrow">PA4 · Spring MVC + Spring JDBC + REST</p>
            <h1>Supervisión de pedidos</h1>
            <p class="subtitulo">
                Revisión: Controller → PedidoRevisionService → Repository JDBC → MySQL.
                Listado: PedidoReporteClient → pedidos-reportes-service.
            </p>
        </div>

        <div class="acciones-cabecera">
            <c:url var="pedidosUrl" value="/pedidos"/>
            <a href="${pedidosUrl}" class="boton-link boton-link-secundario">
                <span aria-hidden="true">←</span>
                Volver a pedidos
            </a>

            <c:url var="logoutUrl" value="/logout"/>
            <form method="post" action="${logoutUrl}">
                <input type="hidden" name="${_csrf.parameterName}" value="${_csrf.token}">
                <button type="submit">Cerrar sesión</button>
            </form>
        </div>
    </header>

    <c:if test="${not empty mensaje}">
        <div class="alerta exito" role="status"><c:out value="${mensaje}"/></div>
    </c:if>
    <c:if test="${not empty error}">
        <div class="alerta error" role="alert"><c:out value="${error}"/></div>
    </c:if>
    <c:if test="${not servicioDisponible}">
        <div class="alerta aviso" role="alert">
            <strong>Servicio de reportes no disponible.</strong>
            <c:out value="${avisoServicio}"/>
            Los datos locales no se modificaron; puede reintentar en unos momentos.
        </div>
    </c:if>

    <section class="tarjeta">
        <h2>Estadísticas de revisión</h2>
        <c:choose>
            <c:when test="${not empty estadisticas}">
                <div class="indicadores">
                    <div class="indicador">
                        <span>Total pedidos</span>
                        <strong id="totalPedidos"><c:out value="${estadisticas.totalPedidos}"/></strong>
                    </div>
                    <div class="indicador">
                        <span>Revisados</span>
                        <strong id="totalRevisados"><c:out value="${estadisticas.totalRevisados}"/></strong>
                    </div>
                    <div class="indicador">
                        <span>Pendientes</span>
                        <strong id="totalPendientes"><c:out value="${estadisticas.totalPendientes}"/></strong>
                    </div>
                    <div class="indicador">
                        <span>% revisado</span>
                        <strong id="porcentajeRevisado">
                            <fmt:formatNumber value="${estadisticas.porcentajeRevisado}"
                                              minFractionDigits="2" maxFractionDigits="2"/> %
                        </strong>
                    </div>
                </div>
            </c:when>
            <c:otherwise>
                <p class="sin-datos">Estadísticas no disponibles.</p>
            </c:otherwise>
        </c:choose>
    </section>

    <section class="tarjeta">
        <div class="titulo-tabla titulo-tabla-acciones">
            <div>
                <h2>Pedidos y estado de revisión</h2>
                <p>Un pedido pendiente puede revisarse una sola vez; la observación queda como trazabilidad.</p>
            </div>
            <c:url var="supervisionUrl" value="/supervision/pedidos"/>
            <form method="get" action="${supervisionUrl}" class="filtro-estado">
                <label>
                    Estado
                    <select name="estado">
                        <option value="" ${empty estado ? 'selected' : ''}>Todos</option>
                        <option value="PENDIENTE" ${estado == 'PENDIENTE' ? 'selected' : ''}>Pendiente</option>
                        <option value="REVISADO" ${estado == 'REVISADO' ? 'selected' : ''}>Revisado</option>
                    </select>
                </label>
                <button type="submit">Filtrar</button>
            </form>
        </div>

        <div class="tabla-scroll">
            <table>
                <thead>
                <tr>
                    <th>ID</th>
                    <th>Cliente</th>
                    <th>Producto</th>
                    <th>Total</th>
                    <th>Estado</th>
                    <th>Revisión</th>
                    <th>Acción</th>
                </tr>
                </thead>
                <tbody>
                <c:forEach var="pedido" items="${pedidos}">
                    <tr id="pedido-${pedido.id}">
                        <td><c:out value="${pedido.id}"/></td>
                        <td><c:out value="${pedido.cliente}"/></td>
                        <td><c:out value="${pedido.productoNombre}"/></td>
                        <td>
                            S/ <fmt:formatNumber value="${pedido.total}" minFractionDigits="2" maxFractionDigits="2"/>
                        </td>
                        <td>
                            <c:choose>
                                <c:when test="${pedido.revisado}">
                                    <span class="estado estado-revisado">REVISADO</span>
                                </c:when>
                                <c:otherwise>
                                    <span class="estado estado-pendiente">PENDIENTE</span>
                                </c:otherwise>
                            </c:choose>
                        </td>
                        <td>
                            <c:if test="${pedido.revisado}">
                                <c:out value="${pedido.observacion}"/><br>
                                <small><c:out value="${fn:replace(pedido.fechaRevision, 'T', ' ')}"/></small>
                            </c:if>
                        </td>
                        <td>
                            <c:choose>
                                <c:when test="${not pedido.revisado and puedeRevisar}">
                                    <c:url var="revisarUrl" value="/supervision/pedidos/${pedido.id}/revisar"/>
                                    <form method="post" action="${revisarUrl}" class="form-revisar">
                                        <input type="hidden" name="${_csrf.parameterName}" value="${_csrf.token}">
                                        <input name="observacion" maxlength="500" required
                                               placeholder="Observación" aria-label="Observación del pedido ${pedido.id}">
                                        <button type="submit">Revisar</button>
                                    </form>
                                </c:when>
                                <c:when test="${not pedido.revisado}">
                                    <small>Solo OPERADOR</small>
                                </c:when>
                                <c:otherwise>
                                    <small>Sin acciones</small>
                                </c:otherwise>
                            </c:choose>
                        </td>
                    </tr>
                </c:forEach>

                <c:if test="${empty pedidos}">
                    <tr>
                        <td colspan="7" class="sin-datos">No hay pedidos para mostrar.</td>
                    </tr>
                </c:if>
                </tbody>
            </table>
        </div>
    </section>

    <c:if test="${puedeRevisar}">
        <section class="tarjeta">
            <h2>Revisar por ID</h2>
            <p class="subtitulo">Permite revisar un pedido aunque el servicio de reportes no esté disponible (la transacción es local).</p>
            <c:url var="revisarIdUrl" value="/supervision/pedidos/0/revisar"/>
            <form method="post" class="form-grid" id="form-revisar-id"
                  onsubmit="this.action=this.action.replace(/\/\d*\/revisar$/, '/' + encodeURIComponent(this.pedidoId.value) + '/revisar');"
                  action="${revisarIdUrl}">
                <input type="hidden" name="${_csrf.parameterName}" value="${_csrf.token}">
                <label>
                    ID del pedido
                    <input name="pedidoId" required value="${fn:escapeXml(pedidoIdIngresado)}">
                </label>
                <label>
                    Observación
                    <input name="observacion" maxlength="500" value="${fn:escapeXml(observacionIngresada)}">
                </label>
                <span></span>
                <button type="submit">Revisar</button>
            </form>
        </section>
    </c:if>
</div>
</body>
</html>
