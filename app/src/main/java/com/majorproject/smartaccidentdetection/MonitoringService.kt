package com.majorproject.smartaccidentdetection

import android.app.*
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.media.MediaPlayer
import android.os.*
import android.util.Log
import androidx.core.app.NotificationCompat

class MonitoringService : Service() {

    private lateinit var detector: AccidentDetector
    private lateinit var locationHelper: LocationHelper

    private var wakeLock: PowerManager.WakeLock? = null
    private var mediaPlayer: MediaPlayer? = null
    private var vibrator: Vibrator? = null

    private val CHANNEL_ID = "monitor_channel"
    private val ALERT_CHANNEL_ID = "accident_alert_channel"

    private var isAlarmActive = false
    private var isCancelled = false

    // ✅ COOLDOWN
    private var isCooldownActive = false

    private val cooldownHandler = Handler(Looper.getMainLooper())

    private var countdownTimer: CountDownTimer? = null

    // ✅ STORE LOCATION
    private var lastLat = 0.0
    private var lastLon = 0.0

    var lastLink = ""

    override fun onCreate() {

        super.onCreate()

        MonitoringServiceInstanceHolder.service = this

        createNotificationChannels()

        startForegroundNotification()

        acquireWakeLock()

        locationHelper = LocationHelper(applicationContext)

        detector = AccidentDetector(this) {

            // ✅ IGNORE DURING COOLDOWN
            if (isCooldownActive) {
                return@AccidentDetector
            }

            if (!isAlarmActive) {

                startEmergencyAlarm()

                // 📍 FETCH LOCATION EARLY
                locationHelper.getLocation { result ->

                    if (result == null) {

                        Log.e(
                            "ACCIDENT_FLOW",
                            "LOCATION FAILED"
                        )

                        return@getLocation
                    }

                    lastLat = result.latitude
                    lastLon = result.longitude
                    lastLink = result.link

                    Log.d(
                        "ACCIDENT_FLOW",
                        "Location stored early"
                    )
                }
            }
        }

        detector.start()
    }

    override fun onDestroy() {

        detector.stop()

        cancelAlarm()

        releaseWakeLock()

        MonitoringServiceInstanceHolder.service = null

        super.onDestroy()
    }

    override fun onBind(intent: Intent?) = null

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int
    ): Int {

        when (intent?.action) {

            "STOP_ALARM" -> {
                cancelAlarm()
            }

            "OPEN_ALARM" -> {
                showFullScreenNotification()
            }
        }

        return START_STICKY
    }

    private fun startForegroundNotification() {

        val notification =
            NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle("Accident Detection Active 🚗")
                .setContentText("Monitoring sensors...")
                .setSmallIcon(android.R.drawable.ic_dialog_alert)
                .setOngoing(true)
                .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {

            startForeground(
                1,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION
            )

        } else {

            startForeground(1, notification)
        }
    }

    private fun createNotificationChannels() {

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {

            val manager =
                getSystemService(
                    Context.NOTIFICATION_SERVICE
                ) as NotificationManager

            val monitorChannel = NotificationChannel(
                CHANNEL_ID,
                "Monitoring",
                NotificationManager.IMPORTANCE_LOW
            )

            val alertChannel = NotificationChannel(
                ALERT_CHANNEL_ID,
                "Accident Alerts",
                NotificationManager.IMPORTANCE_HIGH
            )

            // ✅ Lockscreen visibility
            alertChannel.lockscreenVisibility =
                Notification.VISIBILITY_PUBLIC

            // ✅ vibration
            alertChannel.enableVibration(true)

            manager.createNotificationChannel(
                monitorChannel
            )

            manager.createNotificationChannel(
                alertChannel
            )
        }
    }

    private fun startEmergencyAlarm() {

        if (isAlarmActive) return

        isAlarmActive = true

        isCancelled = false

        detector.stop()

        startCustomAlarm()

        startCountdown()

        // ✅ ONLY THIS
        showFullScreenNotification()
    }

    private fun startCustomAlarm() {

        mediaPlayer?.stop()

        mediaPlayer?.release()

        mediaPlayer = null

        mediaPlayer =
            MediaPlayer.create(
                this,
                R.raw.alarm_sound
            )

        mediaPlayer?.isLooping = true

        mediaPlayer?.start()

        vibrator =
            getSystemService(VIBRATOR_SERVICE)
                    as Vibrator

        val pattern = longArrayOf(
            0,
            800,
            400
        )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {

            vibrator?.vibrate(
                VibrationEffect.createWaveform(
                    pattern,
                    0
                )
            )

        } else {

            @Suppress("DEPRECATION")
            vibrator?.vibrate(pattern, 0)
        }
    }

    private fun startCountdown() {

        countdownTimer?.cancel()

        countdownTimer =
            object : CountDownTimer(
                30000,
                1000
            ) {

                override fun onTick(ms: Long) {}

                override fun onFinish() {

                    if (
                        !isCancelled &&
                        checkSelfPermission(
                            android.Manifest.permission.SEND_SMS
                        ) == PackageManager.PERMISSION_GRANTED
                    ) {

                        stopAlarmSound()

                        // USE STORED LOCATION
                        if (
                            lastLat != 0.0 &&
                            lastLon != 0.0
                        ) {

                            FirebaseHelper.saveAccident(
                                lastLat,
                                lastLon
                            )

                            SmsHelper.sendEmergencySMS(
                                this@MonitoringService,
                                lastLink
                            )

                            Log.d(
                                "ACCIDENT_FLOW",
                                "USED STORED LOCATION"
                            )

                        } else {

                            // FALLBACK LOCATION
                            Log.d(
                                "ACCIDENT_FLOW",
                                "Fetching location after countdown..."
                            )

                            locationHelper.getLocation { result ->

                                if (result == null) {

                                    Log.e(
                                        "ACCIDENT_FLOW",
                                        "LOCATION FAILED AFTER COUNTDOWN"
                                    )

                                    return@getLocation
                                }

                                val lat = result.latitude
                                val lon = result.longitude
                                val link = result.link

                                FirebaseHelper.saveAccident(
                                    lat,
                                    lon
                                )

                                SmsHelper.sendEmergencySMS(
                                    this@MonitoringService,
                                    link
                                )

                                Log.d(
                                    "ACCIDENT_FLOW",
                                    "FETCHED & SENT AFTER COUNTDOWN"
                                )
                            }
                        }
                    }
                }

            }.start()
    }

    private fun showFullScreenNotification() {

        val fullScreenIntent =
            Intent(
                this,
                AlarmActivity::class.java
            ).apply {

                addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                            Intent.FLAG_ACTIVITY_CLEAR_TOP or
                            Intent.FLAG_ACTIVITY_SINGLE_TOP
                )
            }

        val fullScreenPendingIntent =
            PendingIntent.getActivity(
                this,
                100,
                fullScreenIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or
                        PendingIntent.FLAG_IMMUTABLE
            )

        val notification =
            NotificationCompat.Builder(
                this,
                ALERT_CHANNEL_ID
            )
                .setContentTitle("🚨 Accident Detected")
                .setContentText("Emergency alert active")
                .setSmallIcon(android.R.drawable.ic_dialog_alert)

                // ✅ IMPORTANT
                .setPriority(NotificationCompat.PRIORITY_MAX)

                // ✅ Better lockscreen popup
                .setCategory(NotificationCompat.CATEGORY_CALL)

                // ✅ Fullscreen popup
                .setFullScreenIntent(
                    fullScreenPendingIntent,
                    true
                )

                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)

                .setOngoing(true)

                .setAutoCancel(false)

                .build()

        val manager =
            getSystemService(
                Context.NOTIFICATION_SERVICE
            ) as NotificationManager

        manager.notify(999, notification)
    }

    fun cancelAlarm() {

        isCancelled = true

        countdownTimer?.cancel()

        stopAlarmSound()

        isAlarmActive = false

        SmsHelper.reset()

        val manager =
            getSystemService(
                Context.NOTIFICATION_SERVICE
            ) as NotificationManager

        manager.cancel(999)

        // ✅ START 15 SEC COOLDOWN
        startCooldown()
    }

    // ✅ COOLDOWN FUNCTION
    private fun startCooldown() {

        isCooldownActive = true

        detector.stop()

        cooldownHandler.removeCallbacksAndMessages(null)

        cooldownHandler.postDelayed({

            isCooldownActive = false

            detector.start()

            Log.d(
                "ACCIDENT_FLOW",
                "Cooldown finished"
            )

        }, 15000)
    }

    private fun stopAlarmSound() {

        mediaPlayer?.stop()

        mediaPlayer?.release()

        mediaPlayer = null

        vibrator?.cancel()

        vibrator = null
    }

    private fun acquireWakeLock() {

        val pm =
            getSystemService(POWER_SERVICE)
                    as PowerManager

        wakeLock = pm.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK,
            "AccidentApp::WakeLock"
        )

        wakeLock?.acquire(10 * 60 * 1000L)
    }

    private fun releaseWakeLock() {

        wakeLock?.let {

            if (it.isHeld) {
                it.release()
            }
        }
    }
}

// INSTANCE HOLDER
object MonitoringServiceInstanceHolder {

    var service: MonitoringService? = null
}

fun MonitoringServiceInstance(): MonitoringService? {

    return MonitoringServiceInstanceHolder.service
}