#!/data/data/com.termux/files/usr/bin/bash
# Funciones comunes para todos los lanzadores.
# Cada script de servicio define NOMBRE, PUERTO y la función arrancar(),
# luego hace:  source ~/lanzador/comun.sh  y  despachar "$@"

LANZ="$HOME/lanzador"
RUN="$LANZ/run"
LOGS="$LANZ/logs"
mkdir -p "$RUN" "$LOGS"

paso() { echo -e "\e[1;32m▶\e[0m $*"; }
error() { echo -e "\e[1;31m✖\e[0m $*"; }

pid_archivo() { echo "$RUN/$NOMBRE.pid"; }

esta_vivo() {
  local pf; pf=$(pid_archivo)
  [ -f "$pf" ] && kill -0 "$(cat "$pf")" 2>/dev/null
}

responde() {
  curl -s -o /dev/null --max-time 1 "http://127.0.0.1:$PUERTO" 2>/dev/null
}

# Lanza un comando en segundo plano, guarda su PID y su registro
en_fondo() {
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
  for _ in $(seq 1 30); do
    if responde; then paso "$NOMBRE listo → http://127.0.0.1:$PUERTO"; return 0; fi
    sleep 1
  done
  error "$NOMBRE no responde. Últimas líneas del registro:"
  tail -n 20 "$LOGS/$NOMBRE.log"
  return 1
}

detener() {
  if esta_vivo; then
    paso "Deteniendo $NOMBRE"
    kill "$(cat "$(pid_archivo)")" 2>/dev/null
    sleep 1
    esta_vivo && kill -9 "$(cat "$(pid_archivo)")" 2>/dev/null
  fi
  rm -f "$(pid_archivo)"
  # Si ya no queda nada corriendo, soltar el wake-lock
  if [ -z "$(ls -A "$RUN" 2>/dev/null)" ] && command -v termux-wake-unlock >/dev/null; then
    termux-wake-unlock
  fi
}

estado() {
  if responde; then echo "$NOMBRE: EN LÍNEA (puerto $PUERTO)"; else echo "$NOMBRE: APAGADO"; fi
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
  if [ -t 0 ] && [ "${1:-start}" = "start" ]; then
    echo; read -r -p "Enter para cerrar esta ventana…" _
  fi
}
