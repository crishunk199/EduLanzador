#!/data/data/com.termux/files/usr/bin/bash
# Funciones comunes de los lanzadores de EduLanzador.
# Cada script de servicio define NOMBRE, PUERTO y arrancar(), luego:
#   source "$(dirname "$(readlink -f "$0")")/comun.sh"; despachar "$@"

LANZ="$(dirname "$(readlink -f "${BASH_SOURCE[0]}")")"   # carpeta real de los scripts (en el repo)
REPO="$(cd "$LANZ/../.." && pwd)"                         # ~/EduLanzador
SISTEMAS="$REPO/sistemas"
EDU="$HOME/.edulanzador"                                  # estado local (no va en git)
RUN="$EDU/run"
LOGS="$EDU/logs"
CONFIG="$EDU/config.sh"
mkdir -p "$RUN" "$LOGS"

# Configuración (se crea con valores por defecto si no existe)
if [ ! -f "$CONFIG" ]; then
  cat >"$CONFIG" <<'CFG'
# Configuración de EduLanzador
# si = los alumnos pueden entrar desde su cel en la misma red Wi-Fi / punto de acceso
# no = solo desde la tablet
COMPARTIR_EN_RED=si
CFG
fi
source "$CONFIG"
export EDU_DATOS="$HOME/datos"
export EDU_HOST="127.0.0.1"
[ "${COMPARTIR_EN_RED:-si}" = "si" ] && EDU_HOST="0.0.0.0"

paso()  { echo -e "\e[1;32m▶\e[0m $*"; }
error() { echo -e "\e[1;31m✖\e[0m $*"; }

pid_archivo() { echo "$RUN/$NOMBRE.pid"; }

esta_vivo() {
  local pf; pf=$(pid_archivo)
  [ -f "$pf" ] && kill -0 "$(cat "$pf")" 2>/dev/null
}

responde() {
  curl -s -o /dev/null --max-time 1 "http://127.0.0.1:$PUERTO" 2>/dev/null
}

ip_red() {
  ip -4 addr 2>/dev/null | awk '/inet / && $2 !~ /^127\./ {sub(/\/.*/, "", $2); print $2; exit}'
}

# Lanza un comando en segundo plano, guarda su PID y su registro
en_fondo() {
  export PUERTO EDU_HOST
  nohup "$@" >"$LOGS/$NOMBRE.log" 2>&1 &
  echo $! >"$(pid_archivo)"
}

iniciar() {
  if esta_vivo || responde; then
    paso "$NOMBRE ya está en línea en el puerto $PUERTO"
    return 0
  fi
  command -v termux-wake-lock >/dev/null && termux-wake-lock
  paso "Iniciando $NOMBRE…"
  arrancar || { error "Falló el arranque de $NOMBRE"; return 1; }
  for _ in $(seq 1 40); do
    if responde; then
      paso "$NOMBRE listo → http://127.0.0.1:$PUERTO"
      local ip; ip=$(ip_red)
      [ "$EDU_HOST" = "0.0.0.0" ] && [ -n "$ip" ] && paso "Alumnos → http://$ip:$PUERTO"
      return 0
    fi
    sleep 1
  done
  error "$NOMBRE no responde. Últimas líneas del registro:"
  tail -n 20 "$LOGS/$NOMBRE.log"
  return 1
}

detener() {
  local pf; pf=$(pid_archivo)
  if esta_vivo; then
    paso "Deteniendo $NOMBRE"
    kill "$(cat "$pf")" 2>/dev/null
    sleep 1
    esta_vivo && kill -9 "$(cat "$pf")" 2>/dev/null
  fi
  [ -f "$pf" ] && unlink "$pf"
  if [ -z "$(ls -A "$RUN" 2>/dev/null)" ] && command -v termux-wake-unlock >/dev/null; then
    termux-wake-unlock
  fi
}

estado() {
  if responde; then echo "🟢 $NOMBRE (puerto $PUERTO)"; else echo "⚪ $NOMBRE"; fi
}

despachar() {
  case "${1:-start}" in
    start)   iniciar ;;
    stop)    detener ;;
    restart) detener; iniciar ;;
    status)  estado ;;
    log)     tail -n 50 "$LOGS/$NOMBRE.log" ;;
    *) echo "Uso: $0 {start|stop|restart|status|log}" ;;
  esac
  # Si se abrió en una ventana visible de Termux, esperar antes de cerrar
  if [ -t 0 ] && [ "${1:-start}" = "start" ] && [ -z "$EDU_SIN_PAUSA" ]; then
    echo; read -r -p "Enter para cerrar esta ventana…" _
  fi
}
