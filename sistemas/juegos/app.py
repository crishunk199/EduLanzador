"""
Juegos pedagógicos: ruleta, memorama, quiz y línea del tiempo.
Los contenidos se guardan en ~/datos/juegos/*.json y el docente los edita
desde la tablet con un formato de texto sencillo (ver ayuda en cada editor).
"""
import os
import shutil
import sys

from flask import Flask, abort, redirect, render_template, request, url_for

AQUI = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(AQUI, "..", "comun"))
import util  # noqa: E402

PUERTO = 5000
DATOS = util.carpeta_datos("juegos")

app = Flask(__name__)
util.preparar(app, "🎲 Juegos pedagógicos", PUERTO)

JUEGOS = {
    "ruleta": {
        "nombre": "Ruleta", "icono": "🎡",
        "descripcion": "Elige al azar un nombre, un tema o una actividad.",
        "ayuda": "Un elemento por renglón.",
        "ejemplo": "Ana\nBeto\nCarla",
    },
    "memorama": {
        "nombre": "Memorama", "icono": "🃏",
        "descripcion": "Encuentra las parejas: palabra–traducción, operación–resultado…",
        "ayuda": "Una pareja por renglón, separada con =",
        "ejemplo": "agua = atl\n2 × 3 = 6",
    },
    "quiz": {
        "nombre": "Preguntas", "icono": "❓",
        "descripcion": "Preguntas de opción múltiple con puntaje.",
        "ayuda": "Pregunta en un renglón, luego las opciones (la correcta con * al inicio). "
                 "Deja un renglón en blanco entre preguntas.",
        "ejemplo": "¿Cuánto es 2 + 2?\n*4\n3\n5\n\n¿Color del cielo?\n*Azul\nVerde",
    },
    "linea": {
        "nombre": "Línea del tiempo", "icono": "🕰️",
        "descripcion": "Ordena los sucesos del primero al último.",
        "ayuda": "Un suceso por renglón: fecha o número | descripción. "
                 "Se ordenan por el número del inicio.",
        "ejemplo": "1810 | Grito de Dolores\n1821 | Consumación de la Independencia",
    },
}


def archivo(juego):
    return os.path.join(DATOS, f"{juego}.json")


def cargar(juego):
    ruta = archivo(juego)
    if not os.path.exists(ruta):
        ejemplo = os.path.join(AQUI, "ejemplos", f"{juego}.json")
        if os.path.exists(ejemplo):
            shutil.copy(ejemplo, ruta)
    return util.leer_json(ruta, {"sets": []})


def validar(juego):
    if juego not in JUEGOS:
        abort(404)


@app.route("/")
def inicio():
    resumen = {j: len(cargar(j)["sets"]) for j in JUEGOS}
    return render_template("inicio.html", juegos=JUEGOS, resumen=resumen)


@app.route("/jugar/<juego>")
def jugar(juego):
    validar(juego)
    datos = cargar(juego)
    sel = request.args.get("set", 0, type=int)
    return render_template("jugar.html", juego=juego, info=JUEGOS[juego],
                           sets=datos["sets"], sel=sel)


@app.route("/editar/<juego>", methods=["GET", "POST"])
def editar(juego):
    validar(juego)
    util.solo_docente()
    datos = cargar(juego)
    if request.method == "POST":
        accion = request.form.get("accion")
        i = request.form.get("i", type=int)
        titulo = request.form.get("titulo", "").strip() or "Sin título"
        texto = request.form.get("texto", "").replace("\r\n", "\n").strip()
        if accion == "nuevo":
            datos["sets"].append({"titulo": titulo, "texto": texto})
        elif accion == "guardar" and i is not None and 0 <= i < len(datos["sets"]):
            datos["sets"][i] = {"titulo": titulo, "texto": texto}
        elif accion == "borrar" and i is not None and 0 <= i < len(datos["sets"]):
            datos["sets"].pop(i)
        util.guardar_json(archivo(juego), datos)
        return redirect(url_for("editar", juego=juego))
    return render_template("editar.html", juego=juego, info=JUEGOS[juego], sets=datos["sets"])


if __name__ == "__main__":
    util.arrancar(app, PUERTO)
