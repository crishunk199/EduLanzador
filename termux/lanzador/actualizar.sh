#!/data/data/com.termux/files/usr/bin/bash
# Baja la versión más nueva desde GitHub y reinicia lo que estaba encendido
LANZ="$(dirname "$(readlink -f "$0")")"
REPO="$(cd "$LANZ/../.." && pwd)"
echo "== Actualizando EduLanzador desde GitHub =="
cd "$REPO" || exit 1
if git pull --ff-only; then
  bash "$LANZ/instalar.sh" --rapido
  for s in kiwix biblioteca juegos votaciones; do
    if [ -f "$HOME/.edulanzador/run/$s.pid" ]; then
      EDU_SIN_PAUSA=1 bash "$LANZ/$s.sh" restart
    fi
  done
  echo "✔ Actualizado."
else
  echo "✖ No se pudo actualizar. ¿Cambiaste archivos dentro de ~/EduLanzador?"
  echo "  Para descartar esos cambios:  cd ~/EduLanzador && git checkout . && git pull"
fi
echo; read -r -p "Enter para cerrar esta ventana…" _
