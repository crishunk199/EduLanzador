#!/data/data/com.termux/files/usr/bin/bash
# 📖 Biblioteca digital: categorías, buscador y subida de archivos. Contenido en ~/biblioteca
NOMBRE="biblioteca"
PUERTO=8090

arrancar() {
  [ -f "$SISTEMAS/biblioteca/app.py" ] || { error "No encuentro $SISTEMAS/biblioteca (corre actualizar.sh)"; return 1; }
  python -c "import flask" 2>/dev/null || { error "Falta Flask: pip install flask"; return 1; }
  en_fondo python "$SISTEMAS/biblioteca/app.py"
}

source "$(dirname "$(readlink -f "$0")")/comun.sh"
despachar "$@"
