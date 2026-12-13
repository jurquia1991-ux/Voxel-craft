package app.optimizacion.center

import android.app.Activity
import android.os.Bundle
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import android.content.pm.PackageManager
import rikka.shizuku.Shizuku
import android.content.ComponentName
import android.content.ServiceConnection
import android.os.IBinder
import java.util.concurrent.Executors
import org.json.JSONObject

class MainActivity : Activity() {
    private lateinit var webView: WebView
    private val requestCode = 4102
    private val worker = Executors.newSingleThreadExecutor()
    private var statsService: IStatsService? = null
    private val statsArgs by lazy {
        Shizuku.UserServiceArgs(ComponentName(this, StatsUserService::class.java))
            .daemon(false).processNameSuffix("stats").tag("optimizacion-center-stats")
    }
    private val statsConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            statsService = IStatsService.Stub.asInterface(service)
            worker.execute {
                val result = try { statsService?.getSurfaceFlingerLayers() ?: "ERROR: Servicio sin respuesta" }
                    catch (e: Exception) { "ERROR: " + (e.message ?: "fallo de lectura") }
                runOnUiThread { webView.evaluateJavascript("window.showFpsLayers && window.showFpsLayers(" + JSONObject.quote(result) + ");", null) }
            }
        }
        override fun onServiceDisconnected(name: ComponentName?) { statsService = null }
    }
    private val permissionListener = Shizuku.OnRequestPermissionResultListener { code, grantResult ->
        if (code == requestCode) runOnUiThread { webView.evaluateJavascript("window.refreshNativeStatus && window.refreshNativeStatus();", null) }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        webView = WebView(this)
        webView.settings.javaScriptEnabled = true
        webView.settings.domStorageEnabled = true
        webView.settings.allowFileAccess = true
        webView.settings.allowContentAccess = false
        webView.webChromeClient = WebChromeClient()
        webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView, url: String): Boolean {
                return !url.startsWith("file:///android_asset/")
            }
        }
        webView.addJavascriptInterface(NativeBridge(), "OptimizationNative")
        setContentView(webView)
        Shizuku.addRequestPermissionResultListener(permissionListener)
        webView.loadUrl("file:///android_asset/center/index.html")
    }

    override fun onDestroy() {
        Shizuku.removeRequestPermissionResultListener(permissionListener)
        try { Shizuku.unbindUserService(statsArgs, statsConnection, true) } catch (_: Exception) {}
        worker.shutdownNow()
        super.onDestroy()
    }

    inner class NativeBridge {
        @JavascriptInterface
        fun getShizukuStatus(): String {
            val result = JSONObject()
            try {
                if (!Shizuku.pingBinder()) {
                    result.put("state", "Shizuku detenido")
                    result.put("detail", "Inicia Shizuku y vuelve a comprobar.")
                } else if (Shizuku.isPreV11()) {
                    result.put("state", "Versión no compatible")
                    result.put("detail", "Actualiza Shizuku para usar su API actual.")
                } else if (Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) {
                    result.put("state", "Autorización pendiente")
                    result.put("detail", "Shizuku está activo, pero falta autorizar Optimización Center.")
                } else {
                    result.put("state", "Conectado y autorizado")
                    result.put("detail", "Permiso concedido. UID del servicio: " + Shizuku.getUid() + ". No se modifican ajustes del sistema.")
                }
            } catch (e: Exception) {
                result.put("state", "No disponible")
                result.put("detail", e.message ?: "No se pudo consultar Shizuku.")
            }
            return result.toString()
        }

        @JavascriptInterface
        fun scanSurfaceFlingerLayers() {
            runOnUiThread {
                try {
                    if (!Shizuku.pingBinder()) {
                        webView.evaluateJavascript("window.showFpsLayers && window.showFpsLayers('ERROR: Inicia Shizuku primero.');", null)
                    } else if (Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) {
                        webView.evaluateJavascript("window.showFpsLayers && window.showFpsLayers('ERROR: Autoriza Optimización Center en Shizuku primero.');", null)
                    } else {
                        webView.evaluateJavascript("window.showFpsLayers && window.showFpsLayers('Consultando capas gráficas...');", null)
                        Shizuku.bindUserService(statsArgs, statsConnection)
                    }
                } catch (e: Exception) {
                    val message = (e.message ?: "No se pudo iniciar el servicio").replace("'", "")
                    webView.evaluateJavascript("window.showFpsLayers && window.showFpsLayers(" + JSONObject.quote("ERROR: " + message) + ");", null)
                }
            }
        }

        @JavascriptInterface
        fun requestShizukuPermission() {
            runOnUiThread {
                try {
                    if (!Shizuku.pingBinder()) {
                        webView.evaluateJavascript("document.getElementById('shizukuNote').textContent='Primero inicia Shizuku.';", null)
                    } else if (Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) {
                        webView.evaluateJavascript("document.getElementById('shizukuNote').textContent='Optimización Center ya está autorizado.';", null)
                    } else {
                        Shizuku.requestPermission(requestCode)
                    }
                } catch (e: Exception) {
                    val message = (e.message ?: "Error").replace("'", "")
                    webView.evaluateJavascript("document.getElementById('shizukuNote').textContent='${message}';", null)
                }
            }
        }
    }
}
