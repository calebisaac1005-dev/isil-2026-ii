# PA4 - Funciones de apoyo para reproducir los casos desde PowerShell 5.1.
# Uso:  . .\docs\pa4\scripts\pa4-http.ps1 ; Connect-Pa4 -Usuario operador ; Invoke-Revision 9 "Observación"
# La contraseña se toma de $env:PEDIDOS_OPERADOR_PASSWORD / $env:PEDIDOS_CONSULTA_PASSWORD
# (si no existen, se usan los valores de laboratorio del proyecto).

$script:App = 'http://localhost:8081/sistema-pedidos'
$script:Sesion = $null

function Get-Pa4Csrf([string]$html) {
    if ($html -match 'name="_csrf"[^>]*value="([^"]+)"') { return $Matches[1] }
    return $null
}

function Connect-Pa4([string]$Usuario = 'operador') {
    $clave = if ($Usuario -eq 'operador') { $env:PEDIDOS_OPERADOR_PASSWORD } else { $env:PEDIDOS_CONSULTA_PASSWORD }
    if (-not $clave) { $clave = if ($Usuario -eq 'operador') { 'OperadorDemo2026!' } else { 'ConsultaDemo2026!' } }
    $login = Invoke-WebRequest "$script:App/login" -SessionVariable s -UseBasicParsing
    $script:Sesion = $s
    $null = Invoke-WebRequest "$script:App/login" -Method Post -WebSession $script:Sesion -UseBasicParsing `
        -Body @{ username = $Usuario; password = $clave; _csrf = (Get-Pa4Csrf $login.Content) }
    Write-Output "Sesión iniciada como $Usuario"
}

function Invoke-Pa4([string]$Metodo, [string]$Ruta, [hashtable]$Datos = @{}, [switch]$SinCsrf) {
    if ($Metodo -eq 'POST' -and -not $SinCsrf) {
        $pagina = Invoke-WebRequest "$script:App/supervision/pedidos" -WebSession $script:Sesion -UseBasicParsing -ErrorAction SilentlyContinue
        $Datos['_csrf'] = Get-Pa4Csrf $pagina.Content
    }
    try {
        $r = Invoke-WebRequest "$script:App$Ruta" -Method $Metodo -WebSession $script:Sesion -UseBasicParsing `
            -Body $(if ($Metodo -eq 'POST') { $Datos } else { $null }) -MaximumRedirection 0 -ErrorAction Stop
        $codigo = [int]$r.StatusCode; $html = $r.Content; $ubicacion = $r.Headers['Location']
    } catch [System.Net.WebException] {
        $resp = $_.Exception.Response
        $codigo = [int]$resp.StatusCode; $ubicacion = $resp.Headers['Location']
        $html = (New-Object System.IO.StreamReader($resp.GetResponseStream())).ReadToEnd()
    } catch {
        if ($_.Exception.Response) { $codigo = [int]$_.Exception.Response.StatusCode; $ubicacion = $_.Exception.Response.Headers['Location'] }
    }
    $linea = "$Metodo $Ruta -> HTTP $codigo"
    if ($ubicacion) { $linea += "  Location: $ubicacion" }
    Write-Output $linea
    if ($html -match 'class="alerta error"[^>]*>([^<]+)') { Write-Output ("   Mensaje: " + $Matches[1].Trim()) }
    if ($html -match '<strong>Servicio de reportes no disponible\.</strong>\s*([^<]+)') { Write-Output ("   Aviso: " + ($Matches[1] -replace '\s+', ' ').Trim()) }
}

function Invoke-Revision([string]$Id, [string]$Observacion) {
    Invoke-Pa4 POST "/supervision/pedidos/$Id/revisar" @{ observacion = $Observacion }
}
