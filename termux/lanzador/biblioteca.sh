#!/data/data/com.termux/files/usr/bin/bash
# Biblioteca digital: comparte la carpeta ~/biblioteca (PDF, EPUB, imágenes…)
# Organízala en subcarpetas: ~/biblioteca/Primaria, ~/biblioteca/Lecturas, etc.
NOMBRE="biblioteca"
PUERTO=8090
CARPETA="$HOME/biblioteca"

arrancar() {
  mkdir -p "$CARPETA"
  en_fondo python -m http.server "$PUERTO" --bind 127.0.0.1 --directory "$CARPETA"
}

source "$HOME/lanzador/comun.sh"
despachar "$@"
