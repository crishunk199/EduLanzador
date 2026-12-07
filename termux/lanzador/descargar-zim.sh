#!/data/data/com.termux/files/usr/bin/bash
# Abre el buscador del catálogo de Kiwix para descargar enciclopedias en español
LANZ="$(dirname "$(readlink -f "$0")")"
python "$LANZ/buscar-zim.py" "$@"
echo; read -r -p "Enter para cerrar esta ventana…" _
