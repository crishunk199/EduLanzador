"""
Votaciones en vivo para el aula.
- Docente (desde la tablet): crea la pregunta, abre/cierra la votación y ve los resultados en vivo.
- Alumnos: entran desde su celular (misma red Wi-Fi o punto de acceso de la tablet) y votan una vez.
"""
import io
import os
import sys
import threading
import time
import uuid

from flask import Flask, jsonify, make_response, redirect, render_template, request, url_for

sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "comun"))
import util  # noqa: E402

PUERTO = 5001
ARCHIVO = os.path.join(util.carpeta_datos("votaciones"), "estado.json")
CANDADO = threading.Lock()

app = Flask(__name__)
util.preparar(app, "🗳️ Votaciones", PUERTO)


def estado():
    return util.leer_json(ARCHIVO, {"actual": None, "historial": []})


def publico(e):
    a = e["actual"]
    if not a:
        return {"id": None}
    return {"id": a["id"], "pregunta": a["pregunta"], "opciones": a["opciones"],
            "votos": a["votos"], "total": sum(a["votos"]), "abierta": a["abierta"]}


@app.route("/")
def inicio():
    if not util.es_local():
        return redirect(url_for("votar"))
    e = estado()
    return render_template("panel.html", actual=e["actual"], historial=list(reversed(e["historial"]))[:10])


@app.post("/crear")
def crear():
    util.solo_docente()
    pregunta = request.form.get("pregunta", "").strip()
    opciones = [o.strip() for o in request.form.get("opciones", "").splitlines() if o.strip()]
    if not pregunta or len(opciones) < 2:
        return redirect(url_for("inicio"))
    with CANDADO:
        e = estado()
        if e["actual"] and sum(e["actual"]["votos"]):
            e["historial"].append(e["actual"])
        e["actual"] = {"id": uuid.uuid4().hex[:8], "pregunta": pregunta, "opciones": opciones,
                       "votos": [0] * len(opciones), "votantes": [], "abierta": True,
                       "creada": time.strftime("%d/%m/%Y %H:%M")}
        util.guardar_json(ARCHIVO, e)
    return redirect(url_for("inicio"))


@app.post("/control/<accion>")
def control(accion):
    util.solo_docente()
    with CANDADO:
        e = estado()
        a = e["actual"]
        if a:
            if accion == "cerrar":
                a["abierta"] = False
            elif accion == "abrir":
                a["abierta"] = True
            elif accion == "reiniciar":
                a["votos"] = [0] * len(a["opciones"])
                a["votantes"] = []
                a["abierta"] = True
        if accion == "limpiar-historial":
            e["historial"] = []
        util.guardar_json(ARCHIVO, e)
    return redirect(url_for("inicio"))


@app.route("/votar", methods=["GET", "POST"])
def votar():
    votante = request.cookies.get("votante") or uuid.uuid4().hex
    e = estado()
    a = e["actual"]
    mensaje = None
    if request.method == "POST" and a:
        with CANDADO:
            e = estado()
            a = e["actual"]
            i = request.form.get("opcion", type=int)
            if a and request.form.get("id") == a["id"] and a["abierta"] and votante not in a["votantes"] \
                    and i is not None and 0 <= i < len(a["opciones"]):
                a["votos"][i] += 1
                a["votantes"].append(votante)
                util.guardar_json(ARCHIVO, e)
                mensaje = "✅ ¡Gracias! Tu voto se registró."
        resp = make_response(redirect(url_for("votar", ok=1 if mensaje else 0)))
    else:
        ya = bool(a and votante in a["votantes"])
        if request.args.get("ok") == "1":
            mensaje = "✅ ¡Gracias! Tu voto se registró."
        resp = make_response(render_template("votar.html", actual=a, ya_voto=ya, mensaje=mensaje))
    resp.set_cookie("votante", votante, max_age=60 * 60 * 24 * 365, samesite="Lax")
    return resp


@app.route("/api/estado")
def api_estado():
    return jsonify(publico(estado()))


@app.route("/qr.svg")
def qr():
    """Código QR con la dirección para votar (requiere: pip install qrcode)."""
    try:
        import qrcode
        import qrcode.image.svg
    except ImportError:
        return "", 404
    url = f"http://{util.ip_local()}:{util.puerto_real(PUERTO)}/votar"
    img = qrcode.make(url, image_factory=qrcode.image.svg.SvgPathFillImage, box_size=12, border=2)
    buf = io.BytesIO()
    img.save(buf)
    return buf.getvalue(), 200, {"Content-Type": "image/svg+xml", "Cache-Control": "no-store"}


if __name__ == "__main__":
    util.arrancar(app, PUERTO)
