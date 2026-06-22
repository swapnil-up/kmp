package com.stridezen.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat
import com.kmp.platform.currentTimeMillis
import com.stridezen.analytics.CadenceEngine
import com.stridezen.domain.RunningSession
import com.stridezen.domain.SessionManager
import com.kmp.platform.AndroidContext
import com.stridezen.platform.AndroidAudioMetronome
import com.stridezen.platform.AndroidHapticDriver
import com.stridezen.platform.AudioMetronome
import com.stridezen.platform.HapticDriver
import com.stridezen.presentation.SessionPhase
import java.io.File
import java.io.FileWriter

class StrideZenForegroundService : Service(), SensorEventListener, LocationListener {

    private lateinit var sensorManager: SensorManager
    private lateinit var locationManager: LocationManager
    private val cadenceEngine = CadenceEngine()
    private val sessionManager = SessionManager()
    private lateinit var hapticDriver: HapticDriver
    private lateinit var audioMetronome: AudioMetronome

    private var gpsLogFile: File? = null
    private var fileWriter: FileWriter? = null
    private var rawFileWriter: FileWriter? = null

    private val metronomeHandler = Handler(Looper.getMainLooper())
    private var metronomeRunning = false

    private var wasBelowTarget = false
    private var sampleCount = 0L

    override fun onCreate() {
        super.onCreate()
        AndroidContext.init(this)
        hapticDriver = AndroidHapticDriver()
        audioMetronome = AndroidAudioMetronome()
        sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        locationManager = getSystemService(Context.LOCATION_SERVICE) as LocationManager
        setupGpsLogFile()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_PAUSE -> {
                sessionManager.pause()
                pushStateToHolder()
                return START_STICKY
            }
            ACTION_RESUME -> {
                sessionManager.resume()
                pushStateToHolder()
                return START_STICKY
            }
            ACTION_STOP -> {
                sessionManager.stop()
                pushStateToHolder()
                metronomeRunning = false
                metronomeHandler.removeCallbacksAndMessages(null)
                sensorManager.unregisterListener(this)
                locationManager.removeUpdates(this)
                fileWriter?.close()
                rawFileWriter?.close()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_DISCARD -> {
                stopSelf()
                return START_NOT_STICKY
            }
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val typeFlags = ServiceInfo.FOREGROUND_SERVICE_TYPE_HEALTH or
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION
            startForeground(NOTIFICATION_ID, createNotification(), typeFlags)
        } else {
            startForeground(NOTIFICATION_ID, createNotification())
        }

        sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME)
        }

        try {
            locationManager.requestLocationUpdates(
                LocationManager.GPS_PROVIDER, 1000L, 1f, this
            )
        } catch (_: SecurityException) {
        }

        val targetCadence = intent?.getFloatExtra(EXTRA_TARGET_CADENCE, 180f) ?: 180f
        sessionManager.start(targetCadence)
        ServiceStateHolder.setLogFilePath(gpsLogFile?.absolutePath ?: "")
        pushStateToHolder()
        startMetronome()

        return START_STICKY
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event?.sensor?.type != Sensor.TYPE_ACCELEROMETER) return
        sampleCount++
        val x = event.values[0]
        val y = event.values[1]
        val z = event.values[2]
        val magnitude = kotlin.math.sqrt((x * x + y * y + z * z).toDouble()).toFloat()
        val timestampMs = event.timestamp / 1_000_000L
        rawFileWriter?.write("$timestampMs,$x,$y,$z\n")
        val spm = cadenceEngine.processSample(x, y, z, timestampMs)
        sessionManager.updateCadence(spm)
        pushStateToHolder(magnitude)
        handleFeedback()
    }

    private fun handleFeedback() {
        val state = sessionManager.state
        if (state is RunningSession.Tracking) {
            if (state.isBelowTarget && !wasBelowTarget) {
                hapticDriver.pulse(200L)
            }
            wasBelowTarget = state.isBelowTarget
        }
    }

    override fun onLocationChanged(location: Location) {
        val spm = cadenceEngine.currentSpm
        fileWriter?.write(
            "${currentTimeMillis()},${location.latitude},${location.longitude},${location.altitude},$spm\n"
        )
        fileWriter?.flush()
    }

    private fun startMetronome() {
        metronomeRunning = true
        metronomeTick()
    }

    private fun metronomeTick() {
        if (!metronomeRunning) return
        val state = sessionManager.state
        if (state is RunningSession.Tracking) {
            val target = state.targetCadence
            val current = state.currentCadence
            val deficit = (target - current) / target
            val volume = deficit.coerceIn(0f, 1f)
            audioMetronome.setVolume(volume)
            if (volume > 0f) {
                audioMetronome.start()
            }
            val intervalMs = (60_000f / target).toLong()
            metronomeHandler.postDelayed(::metronomeTick, intervalMs)
        } else {
            metronomeHandler.postDelayed(::metronomeTick, 333L)
        }
    }

    private fun setupGpsLogFile() {
        val dir = getExternalFilesDir(null)
        val runId = currentTimeMillis()
        gpsLogFile = File(dir, "run_$runId.csv")
        fileWriter = FileWriter(gpsLogFile, true)
        fileWriter?.write("timestamp,lat,lon,alt,cadence\n")
        val rawFile = File(dir, "raw_$runId.csv")
        rawFileWriter = FileWriter(rawFile, true)
        rawFileWriter?.write("timestamp_ms,x,y,z\n")
    }

    override fun onDestroy() {
        metronomeRunning = false
        metronomeHandler.removeCallbacksAndMessages(null)
        sensorManager.unregisterListener(this)
        locationManager.removeUpdates(this)
        fileWriter?.close()
        rawFileWriter?.close()
        (audioMetronome as? AndroidAudioMetronome)?.release()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}

    private fun createNotification(): Notification {
        val channelId = "stridezen_tracking"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId, "Active Run Tracking", NotificationManager.IMPORTANCE_LOW
            )
            (getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager)
                .createNotificationChannel(channel)
        }

        return NotificationCompat.Builder(this, channelId)
            .setContentTitle("StrideZen Active")
            .setContentText("Focusing on your stride...")
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setOngoing(true)
            .build()
    }

    private fun pushStateToHolder(magnitude: Float = 0f) {
        val s = sessionManager.state
        val phase = when (s) {
            is RunningSession.Idle -> SessionPhase.IDLE
            is RunningSession.Tracking -> SessionPhase.TRACKING
            is RunningSession.Paused -> SessionPhase.PAUSED
            is RunningSession.Summary -> SessionPhase.SUMMARY
        }
        val spm = when (s) {
            is RunningSession.Tracking -> s.currentCadence.toInt()
            is RunningSession.Paused -> s.currentCadence.toInt()
            else -> 0
        }
        val isBelow = when (s) {
            is RunningSession.Tracking -> s.isBelowTarget
            else -> false
        }
        val avgCadence = when (s) {
            is RunningSession.Summary -> s.averageCadence
            else -> 0f
        }
        ServiceStateHolder.push(
            ServiceSnapshot(
                currentSpm = spm,
                isBelowTarget = isBelow,
                sessionPhase = phase,
                targetCadence = s.targetCadence,
                averageCadence = avgCadence,
                elapsedMs = sessionManager.elapsedMs(),
                logFilePath = gpsLogFile?.absolutePath,
                sampleCount = sampleCount,
                currentMagnitude = magnitude
            )
        )
    }

    private fun updateNotification(text: String) {
        val notification = NotificationCompat.Builder(this, "stridezen_tracking")
            .setContentTitle("StrideZen")
            .setContentText(text)
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setOngoing(text != "Run Complete")
            .build()
        val mgr = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        mgr.notify(NOTIFICATION_ID, notification)
    }

    companion object {
        private const val NOTIFICATION_ID = 9001
        const val EXTRA_TARGET_CADENCE = "target_cadence"
        const val ACTION_PAUSE = "com.stridezen.action.PAUSE"
        const val ACTION_RESUME = "com.stridezen.action.RESUME"
        const val ACTION_STOP = "com.stridezen.action.STOP"
        const val ACTION_DISCARD = "com.stridezen.action.DISCARD"
    }
}
