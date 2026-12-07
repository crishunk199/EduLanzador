package com.crishunk.edulanzador

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/**
 * Un "sistema local" que se puede lanzar: Kiwix, biblioteca, juegos, etc.
 * script = nombre del script dentro de ~/lanzador (o ruta absoluta)
 * url    = dirección donde responde cuando ya está encendido
 */
data class Servicio(
    val id: String = UUID.randomUUID().toString(),
    var emoji: String,
    var nombre: String,
    var script: String,
    var url: String,
    var color: String = "#1F6F5C"
) {
    fun toJson(): JSONObject = JSONObject()
        .put("id", id).put("emoji", emoji).put("nombre", nombre)
        .put("script", script).put("url", url).put("color", color)

    companion object {
        fun fromJson(o: JSONObject) = Servicio(
            id = o.optString("id", UUID.randomUUID().toString()),
            emoji = o.optString("emoji", "🧩"),
            nombre = o.optString("nombre", "Sin nombre"),
            script = o.optString("script", ""),
            url = o.optString("url", "http://127.0.0.1:8080"),
            color = o.optString("color", "#1F6F5C")
        )
    }
}

object Almacen {
    private const val PREFS = "edulanzador"
    private const val KEY = "servicios"

    private const val KEY_VERSION = "version_tarjetas"
    private const val VERSION_TARJETAS = 2

    private val predeterminados = listOf(
        Servicio(emoji = "📚", nombre = "Enciclopedia", script = "kiwix.sh",
            url = "http://127.0.0.1:8080", color = "#1F6F5C"),
        Servicio(emoji = "📖", nombre = "Biblioteca", script = "biblioteca.sh",
            url = "http://127.0.0.1:8090", color = "#7A4E2D"),
        Servicio(emoji = "🎲", nombre = "Juegos pedagógicos", script = "juegos.sh",
            url = "http://127.0.0.1:5000", color = "#2D5A8A"),
        Servicio(emoji = "🗳️", nombre = "Votaciones", script = "votaciones.sh",
            url = "http://127.0.0.1:5001", color = "#8A2D5A")
    )

    fun nuevosPredeterminados(): MutableList<Servicio> =
        predeterminados.map { it.copy(id = UUID.randomUUID().toString()) }.toMutableList()

    fun cargar(ctx: Context): MutableList<Servicio> {
        val prefs = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val txt = prefs.getString(KEY, null) ?: return nuevosPredeterminados()
        val guardados = try {
            val arr = JSONArray(txt)
            MutableList(arr.length()) { Servicio.fromJson(arr.getJSONObject(it)) }
        } catch (e: Exception) {
            return nuevosPredeterminados()
        }
        // Al actualizar la app: poner las tarjetas oficiales nuevas y conservar las que agregó el docente
        if (prefs.getInt(KEY_VERSION, 1) < VERSION_TARJETAS) {
            val oficiales = predeterminados.map { it.script }.toSet()
            val lista = nuevosPredeterminados()
            lista.addAll(guardados.filter { it.script !in oficiales })
            guardar(ctx, lista)
            return lista
        }
        return guardados
    }

    fun restaurar(ctx: Context, actuales: List<Servicio>): MutableList<Servicio> {
        val oficiales = predeterminados.map { it.script }.toSet()
        val lista = nuevosPredeterminados()
        lista.addAll(actuales.filter { it.script !in oficiales })
        guardar(ctx, lista)
        return lista
    }

    fun guardar(ctx: Context, lista: List<Servicio>) {
        val arr = JSONArray()
        lista.forEach { arr.put(it.toJson()) }
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY, arr.toString())
            .putInt(KEY_VERSION, VERSION_TARJETAS)
            .apply()
    }
}
