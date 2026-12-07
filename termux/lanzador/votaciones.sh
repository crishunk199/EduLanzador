#!/data/data/com.termux/files/usr/bin/bash
# Sistema de votaciones del grupo (Flask). Cambia PROYECTO/APP a tu ruta real.
NOMBRE="votaciones"
PUERTO=5001
PROYECTO="$HOME/proyectos/votaciones"
APP="app.py"

arrancar() {
  [ -d "$PROYECTO" ] || { error "No existe $PROYECTO (edita votaciones.sh)"; return 1; }
  cd "$PROYECTO" || return 1
  [ -f venv/bin/activate ] && source venv/bin/activate
  en_fondo python -m flask --app "$APP" run --host=127.0.0.1 --port="$PUERTO"
}

source "$HOME/lanzador/comun.sh"
despachar "$@"
