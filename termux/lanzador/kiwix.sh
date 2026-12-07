#!/data/data/com.termux/files/usr/bin/bash
# 📚 Enciclopedia sin internet (Wikipedia, Vikidia, Wikilibros…) con Kiwix.
# Contenido: archivos .zim en ~/zim  (descárgalos con: bash ~/lanzador/descargar-zim.sh)
NOMBRE="kiwix"
PUERTO=8080
CARPETA_ZIM="$HOME/zim"

arrancar() {
  command -v kiwix-serve >/dev/null || { error "Falta kiwix-serve: pkg install kiwix-tools"; return 1; }
  shopt -s nullglob
  local zims=("$CARPETA_ZIM"/*.zim)
  [ ${#zims[@]} -gt 0 ] || { error "No hay archivos .zim en $CARPETA_ZIM (usa descargar-zim.sh)"; return 1; }
  paso "Cargando ${#zims[@]} archivo(s) ZIM"
  en_fondo kiwix-serve --skipInvalid --address="$EDU_HOST" --port="$PUERTO" "${zims[@]}"
}

source "$(dirname "$(readlink -f "$0")")/comun.sh"
despachar "$@"
