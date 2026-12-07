package com.crishunk.edulanzador

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import java.net.HttpURLConnection
import java.net.URL

/**
 * Manda comandos a Termux con el intent RUN_COMMAND.
 * Requiere en Termux:  allow-external-apps = true  (~/.termux/termux.properties)
 */
object Termux {
    const val PAQUETE = "com.termux"
    const val PERMISO = "com.termux.permission.RUN_COMMAND"
    const val HOME = "/data/data/com.termux/files/home"
    const val CARPETA = "$HOME/lanzador"
    private const val BASH = "/data/data/com.termux/files/usr/bin/bash"

    fun instalado(ctx: Context): Boolean = try {
        ctx.packageManager.getPackageInfo(PAQUETE, 0); true
    } catch (e: PackageManager.NameNotFoundException) {
        false
    }

    fun rutaScript(script: String): String =
        if (script.startsWith("/")) script else "$CARPETA/$script"

    /**
     * Ejecuta: bash <script> <accion>
     * @param visible si es true abre una sesión de Termux para ver los pasos en pantalla.
     */
    fun ejecutar(ctx: Context, script: String, accion: String, visible: Boolean = false) {
        val intent = Intent().apply {
            setClassName(PAQUETE, "com.termux.app.RunCommandService")
            action = "com.termux.RUN_COMMAND"
            putExtra("com.termux.RUN_COMMAND_PATH", BASH)
            putExtra("com.termux.RUN_COMMAND_ARGUMENTS", arrayOf(rutaScript(script), accion))
            putExtra("com.termux.RUN_COMMAND_WORKDIR", HOME)
            putExtra("com.termux.RUN_COMMAND_BACKGROUND", !visible)
            // 0 = abrir la sesión nueva y mostrar Termux
            putExtra("com.termux.RUN_COMMAND_SESSION_ACTION", "0")
        }
        try {
            ctx.startService(intent)
        } catch (e: IllegalStateException) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) ctx.startForegroundService(intent)
            else throw e
        }
    }

    /** true si la URL local responde (cualquier código HTTP). Llamar fuera del hilo principal. */
    fun responde(url: String): Boolean = try {
        val c = URL(url).openConnection() as HttpURLConnection
        c.connectTimeout = 800
        c.readTimeout = 800
        c.requestMethod = "GET"
        val code = c.responseCode
        c.disconnect()
        code in 100..599
    } catch (e: Exception) {
        false
    }
}
