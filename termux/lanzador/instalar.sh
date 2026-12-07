#!/data/data/com.termux/files/usr/bin/bash
# Instala / repara EduLanzador en Termux.
#   Primera vez:  pkg install git && git clone https://github.com/crishunk199/EduLanzador ~/EduLanzador
#                 bash ~/EduLanzador/termux/lanzador/instalar.sh
#   Después: desde la app (⚙ → Instalar / reparar) o  bash ~/lanzador/instalar.sh
LANZ="$(dirname "$(readlink -f "$0")")"
REPO="$(cd "$LANZ/../.." && pwd)"
RAPIDO=""; [ "$1" = "--rapido" ] && RAPIDO=1

echo "== EduLanzador: preparando Termux =="

if [ -z "$RAPIDO" ]; then
  pkg update -y
  pkg install -y python curl git iproute2 termux-api || true
  pkg install -y kiwix-tools || echo "⚠ kiwix-tools no se instaló; la enciclopedia no funcionará hasta instalarlo"
fi
python -c "import flask" 2>/dev/null || pip install flask
python -c "import qrcode" 2>/dev/null || pip install qrcode || echo "⚠ Sin qrcode: las votaciones funcionan, pero sin código QR"

# Carpetas de contenido (fuera del repo, nunca se tocan al actualizar)
mkdir -p ~/zim ~/datos ~/.edulanzador/run ~/.edulanzador/logs ~/.termux
if [ ! -d ~/biblioteca ] || [ -z "$(ls -A ~/biblioteca 2>/dev/null)" ]; then
  mkdir -p ~/biblioteca/{"Primaria","Lecturas y cuentos","Docentes","Multimedia"}
  echo "✔ Biblioteca creada con categorías de ejemplo en ~/biblioteca"
fi

# ~/lanzador apunta a los scripts del repo (así se actualizan con git pull)
if [ -d ~/lanzador ] && [ ! -L ~/lanzador ]; then
  for pf in ~/lanzador/run/*.pid; do [ -f "$pf" ] && kill "$(cat "$pf")" 2>/dev/null; done
  RESPALDO=~/lanzador-respaldo-$(date +%Y%m%d-%H%M)
  mv ~/lanzador "$RESPALDO"
  echo "✔ Tu carpeta anterior de scripts quedó en $RESPALDO"
fi
ln -sfn "$LANZ" ~/lanzador
chmod +x "$LANZ"/*.sh "$LANZ"/*.py 2>/dev/null

# Permitir que la app EduLanzador mande comandos a Termux
PROP=~/.termux/termux.properties
touch "$PROP"
if grep -q "^allow-external-apps" "$PROP"; then
  sed -i 's/^allow-external-apps.*/allow-external-apps = true/' "$PROP"
else
  echo "allow-external-apps = true" >> "$PROP"
fi
termux-reload-settings 2>/dev/null || true

echo
echo "✔ Listo. Sistemas en: $REPO/sistemas"
echo "  Contenido:  ~/zim (enciclopedias) · ~/biblioteca (libros) · ~/datos (juegos y votaciones)"
echo "  Ajustes:    ~/.edulanzador/config.sh"
if [ -z "$RAPIDO" ] && [ -t 0 ]; then
  echo; read -r -p "Enter para cerrar esta ventana…" _
fi
