#!/data/data/com.termux/files/usr/bin/bash
# Enciclopedia sin internet (Wikipedia, Wikilibros, Vikidia…) con Kiwix.
# Pon tus archivos .zim en ~/zim  (se descargan de https://library.kiwix.org)
NOMBRE="kiwix"
PUERTO=8080
CARPETA_ZIM="$HOME/zim"

arrancar() {
  command -v kiwix-serve >/dev/null || { error "Falta kiwix-serve: pkg install kiwix-tools"; return 1; }
  shopt -s nullglob
  local zims=("$CARPETA_ZIM"/*.zim)
  [ ${#zims[@]} -gt 0 ] || { error "No hay archivos .zim en $CARPETA_ZIM"; return 1; }
  paso "Cargando ${#zims[@]} archivo(s) ZIM"
  en_fondo kiwix-serve --skipInvalid --address=127.0.0.1 --port="$PUERTO" "${zims[@]}"
}

source "$HOME/lanzador/comun.sh"
despachar "$@"
