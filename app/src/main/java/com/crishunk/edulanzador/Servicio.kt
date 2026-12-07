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

    private val predeterminados = listOf(
        Servicio(emoji = "📚", nombre = "Enciclopedia (Kiwix)", script = "kiwix.sh",
            url = "http://127.0.0.1:8080", color = "#1F6F5C"),
        Servicio(emoji = "📖", nombre = "Biblioteca", script = "biblioteca.sh",
            url = "http://127.0.0.1:8090", color = "#7A4E2D"),
        Servicio(emoji = "🎲", nombre = "Juegos pedagógicos", script = "juegos.sh",
            url = "http://127.0.0.1:5000", color = "#2D5A8A"),
        Servicio(emoji = "🗳️", nombre = "Votaciones", script = "votaciones.sh",
            url = "http://127.0.0.1:5001", color = "#8A2D5A")
    )

    fun cargar(ctx: Context): MutableList<Servicio> {
        val txt = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null)
            ?: return predeterminados.map { it.copy() }.toMutableList()
        return try {
            val arr = JSONArray(txt)
            MutableList(arr.length()) { Servicio.fromJson(arr.getJSONObject(it)) }
        } catch (e: Exception) {
            predeterminados.map { it.copy() }.toMutableList()
        }
    }

    fun guardar(ctx: Context, lista: List<Servicio>) {
        val arr = JSONArray()
        lista.forEach { arr.put(it.toJson()) }
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY, arr.toString()).apply()
    }
}
