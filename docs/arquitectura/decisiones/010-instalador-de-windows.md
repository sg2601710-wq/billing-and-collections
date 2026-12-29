# 010 · Instalador de Windows

**Estado:** aceptada · **Fecha:** 2026-12-29

## Contexto

RNF-04 y RNF-13 piden un ícono en el escritorio, no instalar Java por separado y actualizar sin tocar los datos. El desarrollo se hace en Linux, y un instalador de Windows solo se puede armar en Windows.

## Decisión

- **`jpackage`**, que viene con Java, arma un `.exe` con Java incluido. Se instala para el usuario de Windows, sin permisos de administrador.
- **GitHub Actions** lo arma en una máquina Windows al subir una etiqueta `vX.Y.Z`. Antes corre todas las pruebas, lo instala y comprueba que abra, cierre y conserve los datos. Si algo falla, no se publica. Queda en Releases del repositorio público.
- **Una sola copia abierta:** al arrancar, el sistema toma un archivo de la carpeta de datos (`en-uso.lock`). Si ya está tomado, muestra la pantalla del que está abierto y termina.

## Alternativas

- **Armarlo a mano en una PC con Windows:** hay que preparar esa PC y repetir los pasos en cada versión.
- **Electron o similar:** da una ventana propia, pero suma otro programa para mantener y un instalador mucho más grande.

## Consecuencias

- El instalador no tiene firma digital, que es paga. Windows avisa que el editor es desconocido.
- Los datos están en `%LOCALAPPDATA%\SistemaFacturacion` y el programa en `%LOCALAPPDATA%\Sistema de Facturacion`. Desinstalar borra solo lo segundo.
- El identificador `win-upgrade-uuid` no se puede cambiar: sin él, una versión nueva se instalaría aparte.
