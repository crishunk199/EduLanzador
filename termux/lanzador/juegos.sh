#!/data/data/com.termux/files/usr/bin/bash
# Juegos pedagógicos (tu app Flask, p. ej. EduEsquema: ruleta, líneas del tiempo, mapas mentales)
# ⚠ Cambia PROYECTO y APP a donde tengas tu proyecto.
NOMBRE="juegos"
PUERTO=5000
PROYECTO="$HOME/proyectos/eduesquema"
APP="app.py"

arrancar() {
  [ -d "$PROYECTO" ] || { error "No existe $PROYECTO (edita juegos.sh)"; return 1; }
  cd "$PROYECTO" || return 1
  # Paso opcional: activar entorno virtual si existe
  [ -f venv/bin/activate ] && { paso "Activando venv"; source venv/bin/activate; }
  paso "Arrancando Flask en el puerto $PUERTO"
  en_fondo python -m flask --app "$APP" run --host=127.0.0.1 --port="$PUERTO"
}

source "$HOME/lanzador/comun.sh"
despachar "$@"
