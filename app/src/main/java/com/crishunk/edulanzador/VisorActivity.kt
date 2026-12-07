package com.crishunk.edulanzador

import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity

/** Muestra el sistema local (Kiwix, biblioteca, juegos...) a pantalla completa. */
class VisorActivity : AppCompatActivity() {

    private lateinit var web: WebView

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val url = intent.getStringExtra("url") ?: run { finish(); return }

        web = WebView(this).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.loadWithOverviewMode = true
            settings.useWideViewPort = true
            settings.builtInZoomControls = true
            settings.displayZoomControls = false
            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(v: WebView, req: WebResourceRequest): Boolean {
                    val u = req.url.toString()
                    // PDFs y libros se abren con la app lectora de la tablet
                    if (u.lowercase().let { it.endsWith(".pdf") || it.endsWith(".epub") }) {
                        abrirFuera(u); return true
                    }
                    return false
                }
            }
            setDownloadListener { u, _, _, _, _ -> abrirFuera(u) }
            loadUrl(url)
        }

        val cerrar = TextView(this).apply {
            text = "✕"
            textSize = 22f
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.parseColor("#99000000"))
            gravity = Gravity.CENTER
            setOnClickListener { finish() }
        }
        val d = resources.displayMetrics.density
        val raiz = FrameLayout(this)
        raiz.addView(web, ViewGroup.LayoutParams(-1, -1))
        raiz.addView(cerrar, FrameLayout.LayoutParams((48 * d).toInt(), (48 * d).toInt(),
            Gravity.TOP or Gravity.END).apply { setMargins(0, (8 * d).toInt(), (8 * d).toInt(), 0) })
        setContentView(raiz)

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (web.canGoBack()) web.goBack() else finish()
            }
        })
    }

    private fun abrirFuera(u: String) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(u)))
        } catch (e: Exception) {
            Toast.makeText(this, "No hay app para abrir este archivo", Toast.LENGTH_SHORT).show()
        }
    }
}
