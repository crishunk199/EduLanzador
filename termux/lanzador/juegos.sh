#!/data/data/com.termux/files/usr/bin/bash
# 🎲 Juegos pedagógicos: ruleta, memorama, preguntas y línea del tiempo. Datos en ~/datos/juegos
NOMBRE="juegos"
PUERTO=5000

arrancar() {
  [ -f "$SISTEMAS/juegos/app.py" ] || { error "No encuentro $SISTEMAS/juegos (corre actualizar.sh)"; return 1; }
  python -c "import flask" 2>/dev/null || { error "Falta Flask: pip install flask"; return 1; }
  en_fondo python "$SISTEMAS/juegos/app.py"
}

source "$(dirname "$(readlink -f "$0")")/comun.sh"
despachar "$@"
