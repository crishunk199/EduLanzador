# EduLanzador

App Android para tablet que enciende y abre **sistemas locales del aula** que funcionan sin internet
y que los alumnos pueden usar desde su celular en la misma red (Wi-Fi o punto de acceso de la tablet).

| Tarjeta | Sistema | Puerto | Contenido |
|---|---|---|---|
| 📚 Enciclopedia | Kiwix (Wikipedia, Vikidia, Wikilibros…) | 8080 | `~/zim/*.zim` |
| 📖 Biblioteca | Categorías por carpeta, buscador, subir archivos | 8090 | `~/biblioteca/` |
| 🎲 Juegos pedagógicos | Ruleta, memorama, preguntas, línea del tiempo | 5000 | `~/datos/juegos/` |
| 🗳️ Votaciones | Votación en vivo con código QR | 5001 | `~/datos/votaciones/` |

**Regla general:** los alumnos solo ven y usan; editar contenido, subir archivos y administrar votaciones
solo se puede desde la tablet.

## Estructura

```
EduLanzador/
├── app/                      App Android (Kotlin) — se compila sola con GitHub Actions → Releases
├── sistemas/                 Los sistemas web (Flask)
│   ├── comun/                Estilo, plantilla base y utilidades compartidas
│   ├── biblioteca/
│   ├── juegos/               (ejemplos/ = contenido inicial: náhuatl, tablas, Independencia…)
│   └── votaciones/
└── termux/lanzador/          Scripts que la app manda a Termux (~/lanzador apunta aquí)
    ├── comun.sh              start | stop | restart | status | log para todos
    ├── kiwix.sh biblioteca.sh juegos.sh votaciones.sh
    ├── instalar.sh actualizar.sh estado.sh detener-todo.sh
    ├── descargar-zim.sh + buscar-zim.py   catálogo de Kiwix en español
    └── plantilla.sh          para agregar tus propios sistemas
```

Fuera del repo (nunca se borra al actualizar):

```
~/zim/           enciclopedias .zim
~/biblioteca/    libros y archivos
~/datos/         contenido de juegos y votaciones
~/mis-sistemas/  tus scripts propios (EduEsquema, etc.)
~/.edulanzador/  config.sh, registros (logs) y PIDs
```

## Instalación

1. Instala el APK desde **Releases**.
2. En Termux (solo la primera vez):
   ```bash
   pkg install -y git
   git clone https://github.com/crishunk199/EduLanzador ~/EduLanzador
   bash ~/EduLanzador/termux/lanzador/instalar.sh
   ```
   Si ya lo tenías clonado: `cd ~/EduLanzador && git pull && bash termux/lanzador/instalar.sh`
3. Ajustes → Apps → EduLanzador → Permisos → **Ejecutar comandos en Termux** → Permitir.
4. MatePad: Ajustes → Batería → Inicio de apps → Termux → **Administrar manualmente** (activar todo).

Después, todo se hace desde la app: **⚙ Sistema → Instalar / actualizar todo**.

## Usar con los alumnos

1. Activa el **punto de acceso** de la tablet (o conéctense todos al mismo Wi-Fi).
2. En la app: **⚙ Sistema → Direcciones para los alumnos** (o mantén presionada una tarjeta).
3. Los alumnos escriben esa dirección en el navegador de su cel. En Votaciones pueden escanear el QR.

Para que solo funcione en la tablet: en `~/.edulanzador/config.sh` pon `COMPARTIR_EN_RED=no`.

## Editar contenido de los juegos

Abre Juegos → **✏️ Editar contenido** (solo desde la tablet). Formatos:

- **Ruleta:** un elemento por renglón.
- **Memorama:** `palabra = pareja` por renglón.
- **Preguntas:** pregunta, opciones (la correcta con `*`), renglón en blanco entre preguntas.
- **Línea del tiempo:** `1810 | Grito de Dolores` por renglón.

## Agregar otro sistema (por ejemplo, EduEsquema)

```bash
mkdir -p ~/mis-sistemas
cp ~/lanzador/plantilla.sh ~/mis-sistemas/eduesquema.sh
nano ~/mis-sistemas/eduesquema.sh      # NOMBRE, PUERTO, PROYECTO
```
En la app: **＋ Agregar** → script `/data/data/com.termux/files/home/mis-sistemas/eduesquema.sh`,
URL `http://127.0.0.1:PUERTO`.

## Problemas comunes

- **Una tarjeta no enciende:** mantén presionada → *Iniciar viendo los pasos*.
- **Registros:** `tail ~/.edulanzador/logs/<sistema>.log`
- **Ver qué está encendido:** `bash ~/lanzador/estado.sh`
