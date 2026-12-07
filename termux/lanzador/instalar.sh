#!/data/data/com.termux/files/usr/bin/bash
# Ejecuta UNA VEZ en Termux:  bash ~/lanzador/instalar.sh
set -e
echo "== EduLanzador: preparando Termux =="

pkg update -y
pkg install -y python curl termux-api || true
pkg install -y kiwix-tools || echo "⚠ kiwix-tools no se instaló; la enciclopedia no funcionará hasta instalarlo"
pip install flask || true

mkdir -p ~/zim ~/biblioteca ~/lanzador/run ~/lanzador/logs ~/.termux
chmod +x ~/lanzador/*.sh

# Permitir que EduLanzador mande comandos a Termux
PROP=~/.termux/termux.properties
touch "$PROP"
if grep -q "^allow-external-apps" "$PROP"; then
  sed -i 's/^allow-external-apps.*/allow-external-apps = true/' "$PROP"
else
  echo "allow-external-apps = true" >> "$PROP"
fi
termux-reload-settings || true

echo
echo "✔ Listo. Ahora:"
echo "  1) Ajustes → Apps → EduLanzador → Permisos → 'Ejecutar comandos en Termux' → Permitir"
echo "  2) Copia tus .zim a ~/zim y tus libros a ~/biblioteca"
echo "  3) Edita las rutas en juegos.sh y votaciones.sh"
echo "  4) (Opcional) termux-setup-storage para ver la memoria interna en ~/storage"
