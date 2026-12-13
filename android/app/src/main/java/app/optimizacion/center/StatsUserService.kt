package app.optimizacion.center

import android.os.SystemClock
import java.util.concurrent.TimeUnit

/** Read-only Shizuku UserService. It only lists compositor layers. */
class StatsUserService : IStatsService.Stub() {
    override fun getSurfaceFlingerLayers(): String {
        return try {
            val process = ProcessBuilder("dumpsys", "SurfaceFlinger", "--list")
                .redirectErrorStream(true)
                .start()
            if (!process.waitFor(4, TimeUnit.SECONDS)) {
                process.destroyForcibly()
                return "ERROR: SurfaceFlinger tardó demasiado en responder."
            }
            val output = process.inputStream.bufferedReader().use { it.readText() }
            if (process.exitValue() != 0) "ERROR: No se pudo consultar SurfaceFlinger.\n" + output.take(1200)
            else output.lines().filter { it.isNotBlank() }.take(100).joinToString("\n").take(12000)
        } catch (e: Exception) {
            "ERROR: " + (e.message ?: "consulta no disponible")
        }
    }
}
