package com.crishunk.edulanzador

import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.GridLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import java.util.concurrent.Executors

class MainActivity : AppCompatActivity() {

    private enum class Estado { APAGADO, INICIANDO, EN_LINEA }

    private lateinit var servicios: MutableList<Servicio>
    private val estados = mutableMapOf<String, Estado>()
    private val etiquetas = mutableMapOf<String, TextView>()
    private lateinit var grid: GridLayout
    private lateinit var etiquetaRed: TextView

    private val hilos = Executors.newFixedThreadPool(4)
    private val ui = Handler(Looper.getMainLooper())
    private val dp get() = resources.displayMetrics.density

    private val sondeo = object : Runnable {
        override fun run() {
            revisarTodos()
            actualizarRed()
            ui.postDelayed(this, 4000)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        servicios = Almacen.cargar(this)
        construirPantalla()
        comprobarTermux()
    }

    override fun onResume() {
        super.onResume()
        ui.post(sondeo)
    }

    override fun onPause() {
        super.onPause()
        ui.removeCallbacks(sondeo)
    }

    // ---------- Pantalla ----------

    private fun construirPantalla() {
        val raiz = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(px(20), px(20), px(20), px(20))
        }

        val barra = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val titulo = TextView(this).apply {
            text = "EduLanzador"
            textSize = 30f
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(Color.WHITE)
        }
        etiquetaRed = TextView(this).apply {
            textSize = 14f
            setTextColor(Color.parseColor("#9FC5B8"))
        }
        val textos = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(titulo); addView(etiquetaRed)
        }
        barra.addView(textos, LinearLayout.LayoutParams(0, -2, 1f))
        barra.addView(boton("⏹ Detener todo", "#5A2D2D") { detenerTodo() })
        barra.addView(View(this), LinearLayout.LayoutParams(px(10), 1))
        barra.addView(boton("＋ Agregar", "#E8A33D") { editar(null) })
        barra.addView(View(this), LinearLayout.LayoutParams(px(10), 1))
        barra.addView(boton("⚙ Sistema", "#21403A") { menuSistema() })
        raiz.addView(barra)

        grid = GridLayout(this)
        val scroll = ScrollView(this).apply { addView(grid) }
        raiz.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f).apply { topMargin = px(20) })

        val ayuda = TextView(this).apply {
            text = "Toca para abrir · Mantén presionado para más opciones · Scripts en ~/lanzador"
            textSize = 12f
            setTextColor(Color.parseColor("#6E8F85"))
            gravity = Gravity.CENTER
        }
        raiz.addView(ayuda)
        setContentView(raiz)
        dibujarTarjetas()
    }

    private fun dibujarTarjetas() {
        grid.removeAllViews()
        etiquetas.clear()
        val anchoDp = resources.configuration.screenWidthDp
        val columnas = (anchoDp / 240).coerceIn(2, 5)
        grid.columnCount = columnas
        val anchoTarjeta = ((anchoDp - 40) / columnas - 16)

        servicios.forEach { s ->
            val tarjeta = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setPadding(px(12), px(18), px(12), px(18))
                background = GradientDrawable().apply {
                    cornerRadius = px(22).toFloat()
                    setColor(colorSeguro(s.color))
                }
                isClickable = true
                setOnClickListener { tocar(s) }
                setOnLongClickListener { opciones(s); true }
            }
            tarjeta.addView(TextView(this).apply {
                text = s.emoji; textSize = 52f; gravity = Gravity.CENTER
            })
            tarjeta.addView(TextView(this).apply {
                text = s.nombre; textSize = 18f; gravity = Gravity.CENTER
                setTextColor(Color.WHITE); setTypeface(typeface, Typeface.BOLD)
            })
            val est = TextView(this).apply {
                textSize = 13f; gravity = Gravity.CENTER
                setTextColor(Color.parseColor("#DDEEE8"))
            }
            tarjeta.addView(est)
            etiquetas[s.id] = est
            pintarEstado(s)

            grid.addView(tarjeta, GridLayout.LayoutParams().apply {
                width = px(anchoTarjeta)
                height = px(200)
                setMargins(px(8), px(8), px(8), px(8))
            })
        }
    }

    private fun pintarEstado(s: Servicio) {
        val t = etiquetas[s.id] ?: return
        t.text = when (estados[s.id] ?: Estado.APAGADO) {
            Estado.EN_LINEA -> "🟢 En línea"
            Estado.INICIANDO -> "🟡 Iniciando…"
            Estado.APAGADO -> "⚪ Apagado"
        }
    }

    // ---------- Acciones ----------

    private fun tocar(s: Servicio) {
        when (estados[s.id]) {
            Estado.EN_LINEA -> abrir(s)
            Estado.INICIANDO -> toast("Ya se está iniciando, espera…")
            else -> iniciar(s, visible = false)
        }
    }

    private fun iniciar(s: Servicio, visible: Boolean) {
        if (!listoParaTermux()) return
        try {
            Termux.ejecutar(this, s.script, "start", visible)
        } catch (e: Exception) {
            ayudaConfiguracion("No se pudo mandar el comando a Termux:\n${e.message}")
            return
        }
        estados[s.id] = Estado.INICIANDO
        pintarEstado(s)
        esperarYAbrir(s, intentos = 40) // ~40 s
    }

    private fun esperarYAbrir(s: Servicio, intentos: Int) {
        hilos.execute {
            val ok = Termux.responde(s.url)
            ui.post {
                when {
                    ok -> {
                        estados[s.id] = Estado.EN_LINEA; pintarEstado(s); abrir(s)
                    }
                    intentos > 0 && estados[s.id] == Estado.INICIANDO ->
                        ui.postDelayed({ esperarYAbrir(s, intentos - 1) }, 1000)
                    estados[s.id] == Estado.INICIANDO -> {
                        estados[s.id] = Estado.APAGADO; pintarEstado(s)
                        AlertDialog.Builder(this)
                            .setTitle("${s.nombre} no respondió")
                            .setMessage("Revisa el registro en Termux:\n~/lanzador/logs/\n\n" +
                                "O usa \"Iniciar viendo los pasos\" para ver qué falla.")
                            .setPositiveButton("Ver pasos") { _, _ -> iniciar(s, visible = true) }
                            .setNegativeButton("Cerrar", null).show()
                    }
                }
            }
        }
    }

    private fun abrir(s: Servicio) {
        startActivity(Intent(this, VisorActivity::class.java).putExtra("url", s.url))
    }

    private fun detener(s: Servicio) {
        if (!listoParaTermux()) return
        try {
            Termux.ejecutar(this, s.script, "stop")
            estados[s.id] = Estado.APAGADO; pintarEstado(s)
            toast("Deteniendo ${s.nombre}")
        } catch (e: Exception) {
            ayudaConfiguracion(e.message ?: "")
        }
    }

    private fun detenerTodo() {
        if (!listoParaTermux()) return
        servicios.forEach {
            try { Termux.ejecutar(this, it.script, "stop") } catch (_: Exception) {}
            estados[it.id] = Estado.APAGADO; pintarEstado(it)
        }
        toast("Deteniendo todos los sistemas")
    }

    private fun actualizarRed() {
        hilos.execute {
            val ip = Termux.ipRed()
            ui.post {
                etiquetaRed.text = if (ip != null)
                    "Sistemas del aula · 📡 Alumnos en la red: $ip"
                else "Sistemas del aula · sin internet (sin red para alumnos)"
            }
        }
    }

    private fun menuSistema() {
        val items = arrayOf(
            "🛠 Instalar / actualizar todo (Termux)",
            "⬇ Descargar enciclopedias (Kiwix)",
            "📡 Direcciones para los alumnos",
            "🔁 Restaurar tarjetas originales",
            "❓ Ayuda de configuración"
        )
        AlertDialog.Builder(this).setTitle("⚙ Sistema")
            .setItems(items) { _, i ->
                when (i) {
                    0 -> if (listoParaTermux()) try {
                        Termux.comando(this, Termux.INSTALAR)
                    } catch (e: Exception) { ayudaConfiguracion(e.message ?: "") }
                    1 -> if (listoParaTermux()) try {
                        Termux.ejecutar(this, "descargar-zim.sh", "", visible = true)
                    } catch (e: Exception) { ayudaConfiguracion(e.message ?: "") }
                    2 -> direcciones()
                    3 -> {
                        servicios = Almacen.restaurar(this, servicios)
                        dibujarTarjetas(); toast("Tarjetas restauradas")
                    }
                    4 -> ayudaConfiguracion("Pasos para que todo funcione:")
                }
            }.show()
    }

    private fun direcciones() {
        val ip = Termux.ipRed()
        val texto = if (ip == null) {
            "La tablet no está conectada a ninguna red.\n\nActiva el Wi-Fi o el punto de acceso " +
                "(Ajustes → Conexiones → Punto de acceso) y pide a los alumnos que se conecten."
        } else {
            "Con el cel conectado a la misma red Wi-Fi o al punto de acceso de la tablet, " +
                "los alumnos escriben en el navegador:\n\n" +
                servicios.joinToString("\n\n") { "${it.emoji} ${it.nombre}\n${Termux.urlParaAlumnos(it.url)}" } +
                "\n\nSolo desde la tablet se puede editar o administrar."
        }
        AlertDialog.Builder(this).setTitle("📡 Direcciones para alumnos")
            .setMessage(texto).setPositiveButton("OK", null).show()
    }

    private fun opciones(s: Servicio) {
        val items = arrayOf(
            "▶ Iniciar viendo los pasos (Termux)",
            "🌐 Abrir en el navegador",
            "⏹ Detener",
            "✏️ Editar",
            "🗑 Eliminar",
            "📡 Dirección para los alumnos"
        )
        AlertDialog.Builder(this).setTitle("${s.emoji} ${s.nombre}")
            .setItems(items) { _, i ->
                when (i) {
                    0 -> iniciar(s, visible = true)
                    1 -> try {
                        startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(s.url)))
                    } catch (e: Exception) { toast("No hay navegador") }
                    2 -> detener(s)
                    3 -> editar(s)
                    5 -> AlertDialog.Builder(this).setTitle("📡 ${s.nombre}")
                        .setMessage(Termux.urlParaAlumnos(s.url)?.let {
                            "Los alumnos (en la misma red) entran a:\n\n$it"
                        } ?: "La tablet no está conectada a ninguna red Wi-Fi ni punto de acceso.")
                        .setPositiveButton("OK", null).show()
                    4 -> AlertDialog.Builder(this).setMessage("¿Eliminar ${s.nombre}?")
                        .setPositiveButton("Eliminar") { _, _ ->
                            servicios.remove(s); Almacen.guardar(this, servicios); dibujarTarjetas()
                        }.setNegativeButton("Cancelar", null).show()
                }
            }.show()
    }

    private fun editar(original: Servicio?) {
        val s = original ?: Servicio(emoji = "🧩", nombre = "", script = "",
            url = "http://127.0.0.1:", color = "#3D6B5E")
        val caja = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(px(20), px(8), px(20), 0)
        }
        fun campo(pista: String, valor: String, tipo: Int = InputType.TYPE_CLASS_TEXT) =
            EditText(this).apply { hint = pista; setText(valor); inputType = tipo; caja.addView(this) }

        val eEmoji = campo("Emoji (ej. 📚)", s.emoji)
        val eNombre = campo("Nombre", s.nombre)
        val eScript = campo("Script en ~/lanzador (ej. kiwix.sh)", s.script)
        val eUrl = campo("URL local (ej. http://127.0.0.1:8080)", s.url,
            InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI)
        val eColor = campo("Color (ej. #1F6F5C)", s.color)

        AlertDialog.Builder(this)
            .setTitle(if (original == null) "Nuevo sistema" else "Editar")
            .setView(caja)
            .setPositiveButton("Guardar") { _, _ ->
                s.emoji = eEmoji.text.toString().ifBlank { "🧩" }
                s.nombre = eNombre.text.toString().ifBlank { "Sin nombre" }
                s.script = eScript.text.toString().trim()
                s.url = eUrl.text.toString().trim()
                s.color = eColor.text.toString().trim()
                if (original == null) servicios.add(s)
                Almacen.guardar(this, servicios)
                dibujarTarjetas()
            }
            .setNegativeButton("Cancelar", null).show()
    }

    private fun revisarTodos() {
        servicios.toList().forEach { s ->
            if (estados[s.id] == Estado.INICIANDO) return@forEach
            hilos.execute {
                val ok = Termux.responde(s.url)
                ui.post {
                    if (estados[s.id] != Estado.INICIANDO) {
                        estados[s.id] = if (ok) Estado.EN_LINEA else Estado.APAGADO
                        pintarEstado(s)
                    }
                }
            }
        }
    }

    // ---------- Termux: instalación y permisos ----------

    private fun comprobarTermux() {
        if (!Termux.instalado(this)) {
            AlertDialog.Builder(this).setTitle("Falta Termux")
                .setMessage("Instala Termux desde F-Droid o GitHub (no la versión vieja de Play Store).")
                .setPositiveButton("OK", null).show()
            return
        }
        if (!tienePermiso()) {
            ActivityCompat.requestPermissions(this, arrayOf(Termux.PERMISO), 7)
        }
    }

    private fun tienePermiso() =
        ContextCompat.checkSelfPermission(this, Termux.PERMISO) == PackageManager.PERMISSION_GRANTED

    private fun listoParaTermux(): Boolean {
        if (!Termux.instalado(this)) { comprobarTermux(); return false }
        if (!tienePermiso()) {
            ayudaConfiguracion("EduLanzador no tiene el permiso \"Ejecutar comandos en Termux\".")
            ActivityCompat.requestPermissions(this, arrayOf(Termux.PERMISO), 7)
            return false
        }
        return true
    }

    private fun ayudaConfiguracion(motivo: String) {
        AlertDialog.Builder(this).setTitle("Configurar Termux")
            .setMessage("$motivo\n\n1. En Termux ejecuta una vez:\n" +
                "   bash ~/EduLanzador/termux/lanzador/instalar.sh\n" +
                "   (después puedes usar ⚙ Sistema → Instalar / actualizar)\n\n" +
                "2. Ajustes de Android → Apps → EduLanzador → Permisos → " +
                "\"Ejecutar comandos en Termux\" → Permitir.\n\n" +
                "3. En la MatePad: Ajustes → Batería → Inicio de apps → Termux → " +
                "Administrar manualmente (activar todo), para que no lo cierre.")
            .setPositiveButton("Abrir ajustes de la app") { _, _ ->
                startActivity(Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.parse("package:$packageName")))
            }
            .setNegativeButton("Cerrar", null).show()
    }

    // ---------- Utilidades ----------

    private fun boton(txt: String, color: String, accion: () -> Unit) = Button(this).apply {
        text = txt
        isAllCaps = false
        setTextColor(Color.WHITE)
        background = GradientDrawable().apply {
            cornerRadius = px(14).toFloat(); setColor(Color.parseColor(color))
        }
        setPadding(px(16), 0, px(16), 0)
        setOnClickListener { accion() }
    }

    private fun colorSeguro(c: String) = try { Color.parseColor(c) } catch (e: Exception) {
        Color.parseColor("#3D6B5E")
    }

    private fun px(v: Int) = (v * dp).toInt()
    private fun toast(m: String) = Toast.makeText(this, m, Toast.LENGTH_SHORT).show()

    override fun onConfigurationChanged(newConfig: android.content.res.Configuration) {
        super.onConfigurationChanged(newConfig)
        dibujarTarjetas() // reacomoda columnas al girar la tablet
    }

    override fun onDestroy() {
        super.onDestroy()
        hilos.shutdownNow()
    }
}
