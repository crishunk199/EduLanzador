#!/data/data/com.termux/files/usr/bin/bash
# Muestra qué sistemas están encendidos
LANZ="$(dirname "$(readlink -f "$0")")"
for s in kiwix biblioteca juegos votaciones; do
  EDU_SIN_PAUSA=1 bash "$LANZ/$s.sh" status
done
