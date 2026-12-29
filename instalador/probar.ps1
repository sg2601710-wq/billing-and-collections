# Instala el sistema en la máquina de GitHub y comprueba lo básico, antes de publicarlo. No correr en la PC de uso.
$ErrorActionPreference = 'Stop'
if (-not $env:GITHUB_ACTIONS) { throw 'Esta prueba borra datos: es solo para GitHub Actions.' }

$direccion = 'http://127.0.0.1:8081'
$datos = "$env:LOCALAPPDATA\SistemaFacturacion"
$programa = "$env:LOCALAPPDATA\Sistema de Facturacion\Sistema de Facturacion.exe"

function Esperar([string] $que, [scriptblock] $condicion) {
    $limite = (Get-Date).AddSeconds(90)
    while (-not (& $condicion)) {
        if ((Get-Date) -gt $limite) {
            Get-Content "$datos\registro\facturacion.log" -Tail 60 -ErrorAction Ignore
            throw "No se cumplió: $que"
        }
        Start-Sleep -Milliseconds 300
    }
    Write-Host "Bien: $que"
}
function Responde { try { (Invoke-WebRequest $direccion -TimeoutSec 5).StatusCode -eq 200 } catch { $false } }
function Procesos { @(Get-Process 'Sistema de Facturacion' -ErrorAction Ignore).Count }
function Instalar { 
    $instalador = Start-Process (Get-Item instalador-listo/*.exe) '/quiet' -Wait -PassThru
    if ($instalador.ExitCode -ne 0) { throw "El instalador terminó con el código $($instalador.ExitCode)" }
}
function Salir {
    Invoke-RestMethod "$direccion/api/salir" -Method Post -ContentType 'application/json' -Body '{}'
    Esperar 'al salir se apaga del todo' { (Procesos) -eq 0 }
}

Instalar
if (-not (Test-Path $programa)) { throw "No se instaló en $programa" }
if (-not (Get-ChildItem ([Environment]::GetFolderPath('Desktop')) -Filter 'Sistema de Facturacion.lnk')) {
    throw 'Falta el ícono del escritorio'
}

$reloj = [Diagnostics.Stopwatch]::StartNew()
Start-Process $programa
Esperar 'abre' { Responde }
Write-Host "Tardó $([math]::Round($reloj.Elapsed.TotalSeconds, 1)) segundos en abrir"

$antes = Procesos
Start-Process $programa
Start-Sleep 3
Esperar 'abrirlo otra vez no deja un segundo proceso' { (Procesos) -le $antes }

$nombre = 'Ñandú & Compañía'
Invoke-RestMethod "$direccion/api/empresas" -Method Post -ContentType 'application/json; charset=utf-8' `
    -Body (@{ nombre = $nombre; cuit = $null; esEventual = $false; emails = @() } | ConvertTo-Json) | Out-Null
Salir

# Como en una actualización: los datos tienen que seguir.
Instalar
Start-Process $programa
Esperar 'abre después de reinstalarlo' { Responde }
if ((Invoke-RestMethod "$direccion/api/empresas").nombre -notcontains $nombre) { throw 'Se perdieron los datos' }
Write-Host 'Bien: los datos siguen después de reinstalarlo'
Salir
