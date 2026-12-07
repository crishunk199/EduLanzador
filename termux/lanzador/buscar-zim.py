#!/data/data/com.termux/files/usr/bin/python
"""
Busca contenido en español en el catálogo oficial de Kiwix y lo descarga a ~/zim.

Uso:
  python ~/lanzador/buscar-zim.py              # todo lo que hay en español
  python ~/lanzador/buscar-zim.py wikipedia    # filtrar por palabra
  python ~/lanzador/buscar-zim.py ciencia 300  # filtrar y máximo 300 MB
"""
import os
import re
import shutil
import subprocess
import sys
import urllib.request
import xml.etree.ElementTree as ET

CATALOGO = "https://library.kiwix.org/catalog/v2/entries?lang=spa&count=-1"
DESTINO = os.path.expanduser("~/zim")


def local(tag):
    return tag.rsplit("}", 1)[-1]


def hijo(e, nombre):
    for c in e:
        if local(c.tag) == nombre:
            return (c.text or "").strip()
    return ""


def leer_catalogo():
    print("Consultando el catálogo de Kiwix…")
    req = urllib.request.Request(CATALOGO, headers={"User-Agent": "EduLanzador"})
    datos = urllib.request.urlopen(req, timeout=60).read()
    raiz = ET.fromstring(datos)
    libros = []
    for e in raiz:
        if local(e.tag) != "entry":
            continue
        url, tam = "", 0
        for c in e:
            if local(c.tag) == "link" and c.get("type") == "application/x-zim":
                url = re.sub(r"\.meta4$", "", c.get("href", ""))
                tam = int(c.get("length") or 0)
        if not url:
            continue
        libros.append({
            "titulo": hijo(e, "title"),
            "resumen": hijo(e, "summary"),
            "nombre": hijo(e, "name"),
            "variante": hijo(e, "flavour"),
            "categoria": hijo(e, "category"),
            "url": url,
            "tam": tam,
        })
    return libros


def mb(b):
    return f"{b / 1e9:.1f} GB" if b >= 1e9 else f"{b / 1e6:.0f} MB"


def main():
    filtro = sys.argv[1].lower() if len(sys.argv) > 1 else ""
    limite = float(sys.argv[2]) * 1e6 if len(sys.argv) > 2 else None

    libros = leer_catalogo()
    if filtro:
        libros = [l for l in libros if filtro in " ".join(
            [l["titulo"], l["resumen"], l["nombre"], l["categoria"]]).lower()]
    if limite:
        libros = [l for l in libros if l["tam"] <= limite]
    libros.sort(key=lambda l: l["tam"])

    if not libros:
        print("No se encontró nada con ese filtro.")
        return

    os.makedirs(DESTINO, exist_ok=True)
    libre = shutil.disk_usage(DESTINO).free
    print(f"\nEspacio libre: {mb(libre)}\n")
    for i, l in enumerate(libros, 1):
        var = f" [{l['variante']}]" if l["variante"] else ""
        print(f"{i:3}. {l['titulo']}{var} — {mb(l['tam'])}")
        if l["resumen"]:
            print(f"      {l['resumen'][:90]}")

    sel = input("\nNúmeros a descargar (ej. 1 4 7), Enter para salir: ").split()
    elegidos = [libros[int(n) - 1] for n in sel if n.isdigit() and 0 < int(n) <= len(libros)]
    total = sum(l["tam"] for l in elegidos)
    if not elegidos:
        return
    if total > libre * 0.9:
        print(f"⚠ Necesitas {mb(total)} y solo hay {mb(libre)} libres.")
        if input("¿Continuar de todos modos? (s/n): ").lower() != "s":
            return

    subprocess.run(["termux-wake-lock"], stderr=subprocess.DEVNULL)
    for l in elegidos:
        print(f"\n▶ Descargando {l['titulo']} ({mb(l['tam'])})")
        subprocess.run(["curl", "-L", "-C", "-", "-o",
                        os.path.join(DESTINO, os.path.basename(l["url"])), l["url"]],
                       cwd=DESTINO)
    print("\n✔ Listo. Reinicia la enciclopedia:  bash ~/lanzador/kiwix.sh restart")


if __name__ == "__main__":
    try:
        main()
    except KeyboardInterrupt:
        print("\nCancelado. Si vuelves a elegir el mismo, la descarga continúa donde se quedó.")
