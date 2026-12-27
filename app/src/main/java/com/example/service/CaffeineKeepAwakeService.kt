package com.example.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.CaffeinePreferencesRepository
import com.example.data.CaffeineSettings
import com.example.tile.CaffeineTileService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Lightweight, zero-polling foreground service that holds a screen wake lock
 * only while the user has toggled Caffeine ON.
 *
 * Battery safeguards:
 * - Zero periodic polling or CPU wakeups while active.
 * - Immediately releases wake lock and stops itself on ACTION_SCREEN_OFF (if enabled).
 * - Immediately releases wake lock and stops itself on ACTION_BATTERY_LOW (if enabled).
 * - Optional dim-display wake lock mode and optional auto-off timeout.
 */
class CaffeineKeepAwakeService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var preferencesRepository: CaffeinePreferencesRepository

    private var wakeLock: PowerManager.WakeLock? = null
    private var currentSettings: CaffeineSettings = CaffeineSettings()
    private var activateJob: Job? = null
    private var timeoutJob: Job? = null
    private var isStopping = false
    private var systemEventsReceiverRegistered = false

    private val systemEventsReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.action) {
                Intent.ACTION_SCREEN_OFF -> {
                    if (currentSettings.autoOffOnScreenOff) {
                        deactivateAndStop()
                    }
                }
                Intent.ACTION_BATTERY_LOW -> {
                    if (currentSettings.autoOffOnLowBattery) {
                        deactivateAndStop()
                    }
                }
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        preferencesRepository = CaffeinePreferencesRepository(applicationContext)
        ensureNotificationChannel()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                deactivateAndStop()
                return START_NOT_STICKY
            }
            ACTION_TOGGLE -> {
                if (CaffeineStateHolder.isActive) {
                    deactivateAndStop()
                    return START_NOT_STICKY
                }
                activate(preserveStartTimestamp = false)
            }
            ACTION_UPDATE_SETTINGS -> {
                if (CaffeineStateHolder.isActive) {
                    activate(preserveStartTimestamp = true)
                } else {
                    stopSelf()
                }
            }
            ACTION_START, null -> {
                activate(preserveStartTimestamp = false)
            }
        }
        return START_NOT_STICKY
    }

    private fun activate(preserveStartTimestamp: Boolean) {
        isStopping = false
        activateJob?.cancel()

        // Call startForeground immediately to satisfy Android 12+ FGS start latency requirements.
        val initialNotification = buildNotification(currentSettings)
        startAsForeground(initialNotification)

        activateJob = serviceScope.launch {
            val loadedSettings = runCatching {
                preferencesRepository.getCurrentSettings()
            }.getOrDefault(CaffeineSettings())
            if (isStopping) return@launch
            currentSettings = loadedSettings

            acquireScreenWakeLock(loadedSettings)
            registerSystemEventsReceiverIfNeeded()

            // Refresh notification text in case timeout setting changed.
            startAsForeground(buildNotification(loadedSettings))

            val existingStart = CaffeineStateHolder.state.value.activatedAtElapsedMs
            if (preserveStartTimestamp && existingStart != null) {
                CaffeineStateHolder.markActive(
                    dimDisplayMode = loadedSettings.dimDisplayMode,
                    timeoutMinutes = loadedSettings.timeoutMinutes,
                    nowElapsedMs = existingStart,
                )
            } else {
                CaffeineStateHolder.markActive(
                    dimDisplayMode = loadedSettings.dimDisplayMode,
                    timeoutMinutes = loadedSettings.timeoutMinutes,
                )
            }

            scheduleOptionalTimeout(loadedSettings.timeoutMinutes)
            CaffeineTileService.requestTileSync(applicationContext)
        }
    }

    private fun startAsForeground(notification: Notification) {
        val fgsType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
        } else {
            0
        }
        try {
            ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, fgsType)
        } catch (e: Exception) {
            Log.e(TAG, "Unable to enter foreground for Caffeine service", e)
            deactivateAndStop()
        }
    }

    @Suppress("DEPRECATION")
    private fun acquireScreenWakeLock(settings: CaffeineSettings) {
        releaseWakeLockSafely()

        val powerManager = getSystemService(PowerManager::class.java) ?: return
        val levelFlag = if (settings.dimDisplayMode) {
            PowerManager.SCREEN_DIM_WAKE_LOCK
        } else {
            PowerManager.SCREEN_BRIGHT_WAKE_LOCK
        }
        val lock = powerManager.newWakeLock(
            levelFlag or PowerManager.ON_AFTER_RELEASE,
            WAKELOCK_TAG,
        ).apply {
            setReferenceCounted(false)
        }

        if (settings.timeoutMinutes > 0) {
            lock.acquire(settings.timeoutMinutes * 60_000L)
        } else {
            lock.acquire()
        }
        wakeLock = lock
    }

    private fun scheduleOptionalTimeout(timeoutMinutes: Int) {
        timeoutJob?.cancel()
        timeoutJob = null
        if (timeoutMinutes <= 0) return

        timeoutJob = serviceScope.launch {
            delay(timeoutMinutes * 60_000L)
            deactivateAndStop()
        }
    }

    private fun registerSystemEventsReceiverIfNeeded() {
        if (systemEventsReceiverRegistered) return
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_BATTERY_LOW)
        }
        ContextCompat.registerReceiver(
            this,
            systemEventsReceiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        systemEventsReceiverRegistered = true
    }

    private fun unregisterSystemEventsReceiverSafely() {
        if (!systemEventsReceiverRegistered) return
        runCatching { unregisterReceiver(systemEventsReceiver) }
        systemEventsReceiverRegistered = false
    }

    private fun releaseWakeLockSafely() {
        wakeLock?.let { lock ->
            runCatching {
                if (lock.isHeld) {
                    lock.release()
                }
            }
        }
        wakeLock = null
    }

    private fun deactivateAndStop() {
        isStopping = true
        activateJob?.cancel()
        activateJob = null
        timeoutJob?.cancel()
        timeoutJob = null
        unregisterSystemEventsReceiverSafely()
        releaseWakeLockSafely()
        CaffeineStateHolder.markInactive()
        CaffeineTileService.requestTileSync(applicationContext)
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        isStopping = true
        activateJob?.cancel()
        activateJob = null
        timeoutJob?.cancel()
        timeoutJob = null
        unregisterSystemEventsReceiverSafely()
        releaseWakeLockSafely()
        if (CaffeineStateHolder.isActive) {
            CaffeineStateHolder.markInactive()
            CaffeineTileService.requestTileSync(applicationContext)
        }
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java) ?: return
            val channel = NotificationChannel(
                NOTIFICATION_CHANNEL_ID,
                getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = getString(R.string.notification_channel_description)
                setShowBadge(false)
                setSound(null, null)
                enableVibration(false)
                enableLights(false)
            }
            manager.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(settings: CaffeineSettings): Notification {
        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            this,
            REQUEST_OPEN_APP,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val stopIntent = Intent(this, CaffeineKeepAwakeService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPendingIntent = PendingIntent.getService(
            this,
            REQUEST_TURN_OFF,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val bodyText = if (settings.timeoutMinutes > 0) {
            getString(R.string.notification_text_timeout, settings.timeoutMinutes)
        } else {
            getString(R.string.notification_text_indefinite)
        }

        return NotificationCompat.Builder(this, NOTIFICATION_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_qs_caffeine_on)
            .setContentTitle(getString(R.string.notification_title_active))
            .setContentText(bodyText)
            .setOngoing(true)
            .setSilent(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setContentIntent(contentPendingIntent)
            .addAction(
                R.drawable.ic_qs_caffeine_off,
                getString(R.string.notification_action_turn_off),
                stopPendingIntent,
            )
            .build()
    }

    companion object {
        private const val TAG = "CaffeineService"
        private const val WAKELOCK_TAG = "Caffeine:KeepScreenAwake"
        private const val NOTIFICATION_CHANNEL_ID = "caffeine_awake_status"
        private const val NOTIFICATION_ID = 1001
        private const val REQUEST_OPEN_APP = 101
        private const val REQUEST_TURN_OFF = 102

        const val ACTION_START = "com.example.action.START_CAFFEINE"
        const val ACTION_STOP = "com.example.action.STOP_CAFFEINE"
        const val ACTION_TOGGLE = "com.example.action.TOGGLE_CAFFEINE"
        const val ACTION_UPDATE_SETTINGS = "com.example.action.UPDATE_CAFFEINE_SETTINGS"

        fun start(context: Context): Boolean {
            val intent = Intent(context, CaffeineKeepAwakeService::class.java).apply {
                action = ACTION_START
            }
            return runCatching {
                ContextCompat.startForegroundService(context, intent)
                true
            }.onFailure { error ->
                Log.e(TAG, "Failed to start CaffeineKeepAwakeService", error)
            }.getOrDefault(false)
        }

        fun stop(context: Context) {
            val intent = Intent(context, CaffeineKeepAwakeService::class.java).apply {
                action = ACTION_STOP
            }
            runCatching {
                context.stopService(intent)
            }
            CaffeineStateHolder.markInactive()
            CaffeineTileService.requestTileSync(context)
        }

        fun toggle(context: Context): Boolean {
            return if (CaffeineStateHolder.isActive) {
                stop(context)
                false
            } else {
                start(context)
            }
        }

        fun refreshIfActive(context: Context) {
            if (!CaffeineStateHolder.isActive) return
            val intent = Intent(context, CaffeineKeepAwakeService::class.java).apply {
                action = ACTION_UPDATE_SETTINGS
            }
            runCatching {
                ContextCompat.startForegroundService(context, intent)
            }
        }
    }
}
