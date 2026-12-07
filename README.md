# EduLanzador

App Android para tablet que lanza scripts de Termux y abre sistemas locales del aula
(enciclopedia Kiwix, biblioteca digital, juegos pedagógicos Flask, votaciones) sin internet.

## Cómo funciona
1. Tocas una tarjeta → la app manda `bash ~/lanzador/<script>.sh start` a Termux (intent RUN_COMMAND).
2. El script ejecuta los pasos de lanzamiento y deja el servidor en segundo plano.
3. La app revisa `http://127.0.0.1:PUERTO` cada segundo; cuando responde, lo abre a pantalla completa.
4. 🟢/⚪ muestra qué sistemas están encendidos. Mantén presionada una tarjeta para: ver pasos en Termux,
   abrir en el navegador, detener, editar o eliminar.

## Instalación
### A) Compilar el APK
1. Sube esta carpeta a un repo nuevo en GitHub (p. ej. `Crishunk199/EduLanzador`).
2. Pestaña **Actions** → "Compilar APK" → al terminar descarga el artifact `EduLanzador-apk`.
3. Instala `app-debug.apk` en la tablet.

### B) Preparar Termux (una vez)
```bash
mkdir -p ~/lanzador
# copia el contenido de termux/lanzador/ a ~/lanzador  (p. ej. desde Descargas con termux-setup-storage)
cp ~/storage/downloads/lanzador/*.sh ~/lanzador/
bash ~/lanzador/instalar.sh
```
Luego: **Ajustes → Apps → EduLanzador → Permisos → "Ejecutar comandos en Termux" → Permitir**.

En la MatePad: **Ajustes → Batería → Inicio de apps → Termux → Administrar manualmente** (activar todo),
para que el sistema no cierre los servidores.

### C) Contenido
- Enciclopedia: descarga `.zim` de https://library.kiwix.org (Wikipedia en español, Vikidia, Wikilibros…) → `~/zim`
- Biblioteca: PDFs/EPUB en `~/biblioteca` (con subcarpetas)
- Juegos / votaciones: edita `PROYECTO=` en `juegos.sh` y `votaciones.sh`

## Agregar otro sistema
```bash
cp ~/lanzador/plantilla.sh ~/lanzador/misistema.sh
nano ~/lanzador/misistema.sh   # NOMBRE, PUERTO y pasos dentro de arrancar()
```
En la app: **＋ Agregar** → script `misistema.sh`, URL `http://127.0.0.1:PUERTO`.

Cada script acepta: `start | stop | restart | status | log`. Registros en `~/lanzador/logs/`.

## Sin compilar nada (alternativa rápida)
Termux:Widget pone los scripts de `~/.shortcuts/` como accesos en la pantalla de inicio:
`ln -s ~/lanzador/kiwix.sh ~/.shortcuts/Enciclopedia` (no muestra estado ni abre la página sola).
