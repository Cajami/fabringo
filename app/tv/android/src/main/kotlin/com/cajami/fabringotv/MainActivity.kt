package com.cajami.fabringotv

import android.annotation.SuppressLint
import android.app.Activity
import android.os.Bundle
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient

class MainActivity : Activity() {
    private lateinit var screen: WebView

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        screen = WebView(this).apply {
            setBackgroundColor(0xff090f3a.toInt())
            settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                mediaPlaybackRequiresUserGesture = false
                allowFileAccess = false
                allowContentAccess = false
            }
            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest) = true

                // Only the bundled UI can run here. Audio uses the public Hosting paths.
                override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? {
                    val url = request.url
                    if (url.scheme != "https") return WebResourceResponse("text/plain", "UTF-8", null)
                    if (url.authority != "fabringo-55657.web.app" || !url.path.orEmpty().startsWith("/installed/")) return null
                    val name = url.path.orEmpty().removePrefix("/installed/")
                    val mime = when (name) {
                        "index.html" -> "text/html"
                        "tv.js", "boot.js" -> "application/javascript"
                        "style.css" -> "text/css"
                        "logo.png" -> "image/png"
                        "fabri-win.webp", "fabri-miss.webp" -> "image/webp"
                        "urn_mix.wav" -> "audio/wav"
                        else -> return WebResourceResponse("text/plain", "UTF-8", null)
                    }
                    return WebResourceResponse(mime, null, assets.open(name))
                }
            }
        }
        setContentView(screen)
        screen.requestFocus()
        screen.loadUrl("https://fabringo-55657.web.app/installed/index.html")
    }

    override fun onResume() {
        super.onResume()
        screen.onResume()
        screen.keepScreenOn = true
    }

    override fun onPause() {
        screen.keepScreenOn = false
        screen.onPause()
        super.onPause()
    }

    override fun onDestroy() {
        screen.destroy()
        super.onDestroy()
    }
}
