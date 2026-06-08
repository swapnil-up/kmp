package org.incrementalemom

import android.annotation.SuppressLint
import android.content.Context
import android.media.MediaPlayer
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.android.AndroidSqliteDriver

class AndroidPlatform : Platform {
    override val name: String = "Android ${Build.VERSION.SDK_INT}"
}

@SuppressLint("StaticFieldLeak")
object AndroidContext {
    private var _appContext: Context? = null
    fun init(context: Context) { _appContext = context }
    val appContext: Context? get() = _appContext
}

actual fun currentTimeMillis(): Long = System.currentTimeMillis()

actual fun createSqlDriver(): SqlDriver {
    return AndroidSqliteDriver(
        schema = org.incrementalemom.db.ProudUtilityDatabase.Schema,
        context = AndroidContext.appContext ?: error("AndroidContext not initialized"),
        name = "proudutility.db"
    )
}

actual fun triggerHaptic() {
    try {
        val context = AndroidContext.appContext ?: return
        val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            ?: if (Build.VERSION.SDK_INT >= 31) {
                val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                manager?.defaultVibrator
            } else null
        vibrator?.let { v ->
            if (Build.VERSION.SDK_INT >= 26) {
                v.vibrate(VibrationEffect.createOneShot(300, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                v.vibrate(300)
            }
        }
    } catch (e: Exception) {
        println("triggerHaptic failed: ${e.message}")
    }
}

private val activePlayers = mutableListOf<MediaPlayer>()

actual fun playSound(name: String) {
    try {
        val context = AndroidContext.appContext ?: return
        val id = context.resources.getIdentifier(name, "raw", context.packageName)
        if (id != 0) {
            val player = MediaPlayer.create(context, id)
            player?.setOnCompletionListener {
                it.release()
                activePlayers.remove(it)
            }
            activePlayers.add(player)
            player?.start()
        }
    } catch (e: Exception) {
        println("playSound failed: ${e.message}")
    }
}

actual fun stopAllSounds() {
    activePlayers.forEach { player ->
        if (player.isPlaying) player.stop()
        player.release()
    }
    activePlayers.clear()
}

actual fun getPlatform(): Platform = AndroidPlatform()

actual fun navigationBarBottomDp(): Float {
    val resources = android.content.res.Resources.getSystem()
    val resourceId = resources.getIdentifier("navigation_bar_height", "dimen", "android")
    if (resourceId > 0) {
        val px = resources.getDimensionPixelSize(resourceId)
        return px / resources.displayMetrics.density
    }
    return 0f
}

object TimerServiceDelegate {
    var start: () -> Unit = {}
    var stop: () -> Unit = {}
}

actual fun startTimerService() {
    TimerServiceDelegate.start()
}

actual fun stopTimerService() {
    TimerServiceDelegate.stop()
}
