"""
Biblioteca digital del aula.
Muestra la carpeta ~/biblioteca por categorías (subcarpetas), con buscador.
- Alumnos (desde su cel en la misma red): pueden ver y descargar.
- Docente (desde la tablet): además puede subir archivos y crear carpetas.
"""
import os
import sys
import time
import unicodedata

from flask import Flask, abort, redirect, render_template, request, send_file, url_for
from werkzeug.utils import secure_filename

sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "comun"))
import util  # noqa: E402

PUERTO = 8090
RAIZ = os.path.realpath(os.path.expanduser(os.environ.get("BIBLIOTECA", "~/biblioteca")))
os.makedirs(RAIZ, exist_ok=True)

app = Flask(__name__)
app.config["MAX_CONTENT_LENGTH"] = 2 * 1024 * 1024 * 1024  # 2 GB por subida
util.preparar(app, "📖 Biblioteca", PUERTO)

TIPOS = {
    "📕": {".pdf"},
    "📗": {".epub", ".mobi", ".azw3", ".fb2"},
    "📝": {".doc", ".docx", ".odt", ".rtf", ".txt", ".md"},
    "📊": {".ppt", ".pptx", ".odp", ".xls", ".xlsx", ".ods", ".csv"},
    "🖼️": {".jpg", ".jpeg", ".png", ".gif", ".webp", ".svg"},
    "🎵": {".mp3", ".ogg", ".wav", ".m4a", ".opus"},
    "🎬": {".mp4", ".webm", ".mkv", ".3gp"},
    "🌐": {".html", ".htm"},
    "🗜️": {".zip", ".rar", ".7z"},
}


def icono(nombre):
    ext = os.path.splitext(nombre)[1].lower()
    for ico, exts in TIPOS.items():
        if ext in exts:
            return ico
    return "📄"


def normalizar(t):
    t = unicodedata.normalize("NFD", t.lower())
    return "".join(c for c in t if unicodedata.category(c) != "Mn")


def ruta_segura(rel):
    """Convierte una ruta relativa en absoluta sin permitir salir de ~/biblioteca."""
    ruta = os.path.realpath(os.path.join(RAIZ, rel))
    if ruta != RAIZ and not ruta.startswith(RAIZ + os.sep):
        abort(404)
    return ruta


def tam_legible(b):
    for u in ("B", "KB", "MB", "GB"):
        if b < 1024:
            return f"{b:.0f} {u}" if u == "B" else f"{b:.1f} {u}"
        b /= 1024
    return f"{b:.1f} TB"


def contar_archivos(ruta):
    total = 0
    for _, _, archivos in os.walk(ruta):
        total += sum(1 for a in archivos if not a.startswith("."))
    return total


def listar(ruta):
    carpetas, archivos = [], []
    for nombre in sorted(os.listdir(ruta), key=normalizar):
        if nombre.startswith("."):
            continue
        completo = os.path.join(ruta, nombre)
        rel = os.path.relpath(completo, RAIZ)
        if os.path.isdir(completo):
            carpetas.append({"nombre": nombre, "rel": rel, "cuantos": contar_archivos(completo)})
        else:
            st = os.stat(completo)
            archivos.append({"nombre": nombre, "rel": rel, "icono": icono(nombre),
                             "tam": tam_legible(st.st_size), "fecha": st.st_mtime})
    return carpetas, archivos


def migas(rel):
    partes, acum = [], ""
    for p in [x for x in rel.split("/") if x and x != "."]:
        acum = f"{acum}/{p}" if acum else p
        partes.append({"nombre": p, "rel": acum})
    return partes


@app.route("/")
@app.route("/ver/<path:rel>")
def ver(rel=""):
    ruta = ruta_segura(rel)
    if os.path.isfile(ruta):
        return redirect(url_for("archivo", rel=rel))
    carpetas, archivos = listar(ruta)
    recientes = []
    if not rel:
        todos = []
        for base, _, nombres in os.walk(RAIZ):
            for n in nombres:
                if not n.startswith("."):
                    c = os.path.join(base, n)
                    todos.append({"nombre": n, "rel": os.path.relpath(c, RAIZ),
                                  "icono": icono(n), "fecha": os.path.getmtime(c)})
        recientes = sorted(todos, key=lambda a: a["fecha"], reverse=True)[:8]
    return render_template("biblioteca.html", rel=rel, migas=migas(rel), carpetas=carpetas,
                           archivos=archivos, recientes=recientes)


@app.route("/buscar")
def buscar():
    q = request.args.get("q", "").strip()
    resultados = []
    if q:
        nq = normalizar(q)
        for base, _, nombres in os.walk(RAIZ):
            for n in nombres:
                rel = os.path.relpath(os.path.join(base, n), RAIZ)
                if not n.startswith(".") and nq in normalizar(rel):
                    resultados.append({"nombre": n, "rel": rel, "icono": icono(n),
                                       "carpeta": os.path.dirname(rel) or "Inicio"})
    return render_template("buscar.html", q=q, resultados=resultados[:300])


@app.route("/archivo/<path:rel>")
def archivo(rel):
    ruta = ruta_segura(rel)
    if not os.path.isfile(ruta):
        abort(404)
    descargar = request.args.get("descargar") == "1"
    return send_file(ruta, as_attachment=descargar, conditional=True)


@app.post("/subir")
def subir():
    util.solo_docente()
    rel = request.form.get("rel", "")
    destino = ruta_segura(rel)
    for f in request.files.getlist("archivos"):
        if f and f.filename:
            nombre = secure_filename(f.filename) or f"archivo_{int(time.time())}"
            # conservar acentos y ñ que secure_filename elimina, si el nombre original es seguro
            original = os.path.basename(f.filename.replace("\\", "/"))
            if original and "/" not in original and not original.startswith("."):
                nombre = original
            f.save(os.path.join(destino, nombre))
    return redirect(url_for("ver", rel=rel) if rel else url_for("ver"))


@app.post("/carpeta")
def carpeta():
    util.solo_docente()
    rel = request.form.get("rel", "")
    nombre = request.form.get("nombre", "").strip().replace("/", "-")
    if nombre and not nombre.startswith("."):
        os.makedirs(os.path.join(ruta_segura(rel), nombre), exist_ok=True)
    return redirect(url_for("ver", rel=rel) if rel else url_for("ver"))


@app.post("/borrar")
def borrar():
    util.solo_docente()
    rel = request.form.get("rel", "")
    ruta = ruta_segura(rel)
    if os.path.isfile(ruta):
        papelera = os.path.join(RAIZ, ".papelera")
        os.makedirs(papelera, exist_ok=True)
        os.replace(ruta, os.path.join(papelera, f"{int(time.time())}_{os.path.basename(ruta)}"))
    padre = os.path.dirname(rel)
    return redirect(url_for("ver", rel=padre) if padre else url_for("ver"))


if __name__ == "__main__":
    util.arrancar(app, PUERTO)
