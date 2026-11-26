#!/usr/bin/env bash
# =====================================================================
# PA4 - Ejecución reproducible de los casos 1, 2, 3 y 5 (el caso 4 es una
# prueba de integración: PedidoRevisionRollbackIntegrationTest).
#
# Requisitos: MySQL (pedidosdb) con database/pa4_revision_pedidos.sql aplicado,
# inventario-service en :8082, pedidos-reportes-service en :8083 y
# sistema-pedidos-springboot en :8081.
#
# Uso (Git Bash):
#   MYSQL="mysql -u root -p" ./docs/pa4/scripts/casos_pa4.sh 1   # caso 1
#   ./docs/pa4/scripts/casos_pa4.sh 2 | 3 | 5a | 5b
#   (5b: ejecutar DESPUÉS de detener pedidos-reportes-service en :8083)
#
# Variables opcionales: MYSQL, OPERADOR_PASSWORD, EVIDENCIAS.
# =====================================================================
set -u

APP="http://localhost:8081/sistema-pedidos"
REP="http://localhost:8083/pedidos-reportes-service/api/v1/pedidos"
INV="http://localhost:8082/inventario-service/api/inventario/productos"
MYSQL="${MYSQL:-mysql -u root --default-character-set=utf8mb4}"
OPERADOR_PASSWORD="${OPERADOR_PASSWORD:-OperadorDemo2026!}"
DIR="$(cd "$(dirname "$0")/.." && pwd)"
EVIDENCIAS="${EVIDENCIAS:-$DIR/evidencias}"
JAR="$(mktemp)"
mkdir -p "$EVIDENCIAS"

sql() { $MYSQL -t -D pedidosdb -e "$1" 2>/dev/null; }

# Codifica en UTF-8 (curl.exe en Git Bash recibe los argumentos en cp1252).
enc() { python -c 'import sys,urllib.parse;print(urllib.parse.quote(sys.argv[1]))' "$1"; }

csrf_de() { sed -n 's/.*name="_csrf"[^>]*value="\([^"]*\)".*/\1/p' | head -1; }

login() {
  local token
  token=$(curl -s -c "$JAR" -b "$JAR" "$APP/login" | csrf_de)
  curl -s -o /dev/null -c "$JAR" -b "$JAR" -X POST "$APP/login" \
    --data-urlencode "username=operador" \
    --data-urlencode "password=$OPERADOR_PASSWORD" \
    --data-urlencode "_csrf=$token"
}

token_actual() { curl -s -c "$JAR" -b "$JAR" "$APP/supervision/pedidos" | csrf_de; }

revisar() { # $1 = id (texto), $2 = observacion
  local token
  token=$(token_actual)
  echo "POST $APP/supervision/pedidos/$1/revisar  observacion='$2'"
  curl -s -o /tmp/pa4_resp.html -c "$JAR" -b "$JAR" -X POST \
    -w "HTTP %{http_code}  Location: %{redirect_url}\n" \
    "$APP/supervision/pedidos/$1/revisar" \
    --data "observacion=$(enc "$2")" --data-urlencode "_csrf=$token"
  local msg
  msg=$(grep -o 'class="alerta error"[^<]*>[^<]*' /tmp/pa4_resp.html | sed 's/.*>//')
  [ -n "$msg" ] && echo "Mensaje mostrado en la JSP: $msg"
}

estado_bd() { # $1 = id
  echo "-- MySQL: pedido $1 y su trazabilidad"
  sql "SELECT id, cliente, producto_codigo, total, revisado FROM pedido WHERE id = $1;"
  sql "SELECT id, pedido_id, observacion, fecha_revision FROM pedido_revision WHERE pedido_id = $1;"
  sql "SELECT COUNT(*) AS filas_pedido_revision_total FROM pedido_revision;"
}

ultimo_id() { $MYSQL -N -D pedidosdb -e "SELECT MAX(id) FROM pedido;" 2>/dev/null; }

caso1() {
  echo "===== CASO 1: Revisión correcta ($(date '+%Y-%m-%d %H:%M:%S')) ====="
  login
  echo "-- Stock en inventario-service ANTES (LAP-001):"
  curl -s "$INV" | grep -o '{[^}]*LAP-001[^}]*}'; echo
  local token
  token=$(curl -s -c "$JAR" -b "$JAR" "$APP/pedidos" | csrf_de)
  echo "POST $APP/pedidos  cliente='Caleb Sotomayor' productoCodigo=LAP-001 cantidad=1 (flujo existente)"
  curl -s -o /dev/null -c "$JAR" -b "$JAR" -X POST -w "HTTP %{http_code}  Location: %{redirect_url}\n" \
    "$APP/pedidos" --data-urlencode "cliente=Caleb Sotomayor" \
    --data-urlencode "productoCodigo=LAP-001" --data-urlencode "cantidad=1" \
    --data-urlencode "_csrf=$token"
  echo "-- Stock en inventario-service DESPUÉS (LAP-001):"
  curl -s "$INV" | grep -o '{[^}]*LAP-001[^}]*}'; echo
  local id
  id=$(ultimo_id)
  echo "$id" > "$EVIDENCIAS/.pedido_caso1"
  echo; echo "== ANTES de revisar el pedido $id =="
  estado_bd "$id"
  echo; echo "== REVISIÓN =="
  revisar "$id" "Pedido verificado con el cliente por teléfono"
  echo; echo "== DESPUÉS de revisar el pedido $id =="
  estado_bd "$id"
  echo; echo "-- GET $REP/revisiones?estado=REVISADO"
  curl -s "$REP/revisiones?estado=REVISADO"; echo
}

caso2() {
  local id
  id=$(cat "$EVIDENCIAS/.pedido_caso1")
  echo "===== CASO 2: Revisión duplicada del pedido $id ($(date '+%Y-%m-%d %H:%M:%S')) ====="
  login
  echo "== ANTES =="; estado_bd "$id"
  echo; echo "== SEGUNDA REVISIÓN =="
  revisar "$id" "Intento de segunda revisión"
  echo; echo "== DESPUÉS (sin cambios: una sola fila, misma observación) =="; estado_bd "$id"
}

caso3() {
  echo "===== CASO 3: Validaciones e ID inexistente ($(date '+%Y-%m-%d %H:%M:%S')) ====="
  login
  local pendiente
  pendiente=$($MYSQL -N -D pedidosdb -e "SELECT MIN(id) FROM pedido WHERE revisado = FALSE;" 2>/dev/null)
  echo "== ANTES =="
  sql "SELECT COUNT(*) AS revisados FROM pedido WHERE revisado = TRUE;"
  sql "SELECT COUNT(*) AS filas_pedido_revision FROM pedido_revision;"
  echo; echo "-- 3a) pedidoId = 0";            revisar "0" "Observación válida"
  echo; echo "-- 3b) pedidoId = -5";           revisar "-5" "Observación válida"
  echo; echo "-- 3c) pedidoId no numérico";    revisar "abc" "Observación válida"
  echo; echo "-- 3d) observación vacía (pedido pendiente $pendiente)"; revisar "$pendiente" "   "
  echo; echo "-- 3e) ID no registrado 999999"; revisar "999999" "Observación válida"
  echo; echo "-- 3f) REST: estado inválido"
  curl -s -i "$REP/revisiones?estado=ANULADO" | sed -n '1p;/^Content-Type/p;$p'; echo
  echo; echo "== DESPUÉS (sin escrituras parciales) =="
  sql "SELECT COUNT(*) AS revisados FROM pedido WHERE revisado = TRUE;"
  sql "SELECT COUNT(*) AS filas_pedido_revision FROM pedido_revision;"
  sql "SELECT id, revisado FROM pedido WHERE id = $pendiente;"
}

caso5a() {
  echo "===== CASO 5a: pedidos-reportes-service DISPONIBLE ($(date '+%Y-%m-%d %H:%M:%S')) ====="
  for url in "$REP/revisiones" "$REP/revisiones?estado=PENDIENTE" "$REP/revisiones?estado=REVISADO" "$REP/estadisticas/revisiones"; do
    echo; echo "GET $url"
    curl -s -i "$url" | sed -n '1p;/^Content-Type/p'
    curl -s "$url"; echo
  done
  login
  echo; echo "GET $APP/supervision/pedidos (JSP)"
  curl -s -o /dev/null -b "$JAR" -w "HTTP %{http_code}\n" "$APP/supervision/pedidos"
}

caso5b() {
  echo "===== CASO 5b: pedidos-reportes-service DETENIDO ($(date '+%Y-%m-%d %H:%M:%S')) ====="
  echo "-- Puerto 8083:"; curl -s -o /dev/null -w "HTTP %{http_code} (000 = sin conexión)\n" "$REP/estadisticas/revisiones"
  login
  echo; echo "GET $APP/supervision/pedidos"
  curl -s -o /tmp/pa4_sup.html -b "$JAR" -w "HTTP %{http_code}\n" "$APP/supervision/pedidos"
  grep -o 'Servicio de reportes no disponible.</strong>[^<]*' /tmp/pa4_sup.html | sed 's/<\/strong>/ /'
  echo "¿Se expone traza técnica? $(grep -c -i 'exception\|at org\.' /tmp/pa4_sup.html) coincidencias"
  local pendiente
  pendiente=$($MYSQL -N -D pedidosdb -e "SELECT MIN(id) FROM pedido WHERE revisado = FALSE;" 2>/dev/null)
  echo; echo "== Base local ANTES (pedido $pendiente) =="; estado_bd "$pendiente"
  echo; echo "-- La revisión es local a MySQL: no depende de :8083"
  revisar "$pendiente" "Revisado con el servicio de reportes detenido"
  echo; echo "== Base local DESPUÉS (consistente: 1 UPDATE + 1 INSERT) =="; estado_bd "$pendiente"
  sql "SELECT COUNT(*) AS pedidos_revisados_sin_traza FROM pedido p LEFT JOIN pedido_revision r ON r.pedido_id = p.id WHERE p.revisado = TRUE AND r.id IS NULL;"
}

case "${1:-}" in
  1) caso1 ;; 2) caso2 ;; 3) caso3 ;; 5a) caso5a ;; 5b) caso5b ;;
  *) echo "Uso: $0 1|2|3|5a|5b"; exit 1 ;;
esac
rm -f "$JAR"
