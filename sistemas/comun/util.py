"""Utilidades compartidas por los sistemas de EduLanzador (biblioteca, juegos, votaciones)."""
import json
import os
import socket

from flask import abort, request, send_from_directory
from jinja2 import ChoiceLoader, FileSystemLoader

COMUN = os.path.dirname(os.path.abspath(__file__))
DATOS = os.path.expanduser(os.environ.get("EDU_DATOS", "~/datos"))


def ip_local():
    """IP de la tablet en la red Wi-Fi / punto de acceso (para que entren los alumnos)."""
    try:
        s = socket.socket(socket.AF_INET, socket.SOCK_DGRAM)
        s.connect(("10.255.255.255", 1))
        ip = s.getsockname()[0]
        s.close()
        return ip
    except OSError:
        return "127.0.0.1"


def es_local():
    """True si la petición viene de la propia tablet (el docente)."""
    return request.remote_addr in ("127.0.0.1", "::1", "localhost")


def solo_docente():
    if not es_local():
        abort(403)


def carpeta_datos(nombre):
    ruta = os.path.join(DATOS, nombre)
    os.makedirs(ruta, exist_ok=True)
    return ruta


def leer_json(ruta, defecto):
    try:
        with open(ruta, encoding="utf-8") as f:
            return json.load(f)
    except (OSError, ValueError):
        return defecto


def guardar_json(ruta, datos):
    tmp = ruta + ".tmp"
    with open(tmp, "w", encoding="utf-8") as f:
        json.dump(datos, f, ensure_ascii=False, indent=2)
    os.replace(tmp, ruta)


def preparar(app, nombre_sistema, puerto):
    """Registra la plantilla base y el CSS comunes, y datos útiles para las plantillas."""
    app.jinja_loader = ChoiceLoader([
        app.jinja_loader,
        FileSystemLoader(os.path.join(COMUN, "templates")),
    ])

    @app.route("/comun/<path:archivo>")
    def _comun(archivo):
        return send_from_directory(COMUN, archivo)

    @app.context_processor
    def _ctx():
        return {
            "sistema": nombre_sistema,
            "es_docente": es_local(),
            "url_red": f"http://{ip_local()}:{puerto_real(puerto)}",
        }


def puerto_real(defecto):
    return int(os.environ.get("PUERTO", defecto))


def arrancar(app, puerto):
    host = os.environ.get("EDU_HOST", "127.0.0.1")
    app.run(host=host, port=puerto_real(puerto), debug=False, threaded=True)
