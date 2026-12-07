#!/data/data/com.termux/files/usr/bin/bash
# 🗳️ Votaciones en vivo: los alumnos votan desde su cel. Datos en ~/datos/votaciones
NOMBRE="votaciones"
PUERTO=5001

arrancar() {
  EDU_HOST="0.0.0.0"   # siempre en red: los alumnos votan desde su cel
  [ -f "$SISTEMAS/votaciones/app.py" ] || { error "No encuentro $SISTEMAS/votaciones (corre actualizar.sh)"; return 1; }
  python -c "import flask" 2>/dev/null || { error "Falta Flask: pip install flask"; return 1; }
  en_fondo python "$SISTEMAS/votaciones/app.py"
}

source "$(dirname "$(readlink -f "$0")")/comun.sh"
despachar "$@"
