#!/data/data/com.termux/files/usr/bin/bash
# Copia este archivo para agregar otro sistema:
#   cp ~/lanzador/plantilla.sh ~/lanzador/misistema.sh
# y en la app: ＋ Agregar → script "misistema.sh", URL "http://127.0.0.1:PUERTO"
NOMBRE="misistema"
PUERTO=8100

arrancar() {
  # Pon aquí los pasos de lanzamiento, en orden. El ÚLTIMO debe ir con en_fondo.
  paso "Paso 1: preparar carpeta"
  cd "$HOME" || return 1
  paso "Paso 2: lanzar servidor"
  en_fondo python -m http.server "$PUERTO" --bind 127.0.0.1
}

source "$HOME/lanzador/comun.sh"
despachar "$@"
