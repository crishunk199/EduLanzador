#!/data/data/com.termux/files/usr/bin/bash
# Plantilla para agregar OTRO sistema (por ejemplo tu propio proyecto Flask, como EduEsquema).
# Guárdalo FUERA del repo para que no se pierda al actualizar:
#   mkdir -p ~/mis-sistemas && cp ~/lanzador/plantilla.sh ~/mis-sistemas/eduesquema.sh
# En la app: ＋ Agregar → script "/data/data/com.termux/files/home/mis-sistemas/eduesquema.sh",
#            URL "http://127.0.0.1:PUERTO"
NOMBRE="misistema"
PUERTO=8100
PROYECTO="$HOME/proyectos/misistema"

arrancar() {
  # Pasos de lanzamiento, en orden. El ÚLTIMO va con en_fondo.
  cd "$PROYECTO" || { error "No existe $PROYECTO"; return 1; }
  [ -f venv/bin/activate ] && { paso "Activando venv"; source venv/bin/activate; }
  paso "Arrancando servidor"
  en_fondo python -m flask --app app.py run --host="$EDU_HOST" --port="$PUERTO"
}

source "$HOME/lanzador/comun.sh"
despachar "$@"
