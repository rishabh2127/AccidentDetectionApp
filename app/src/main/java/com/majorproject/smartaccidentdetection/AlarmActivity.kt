package com.majorproject.smartaccidentdetection

import android.Manifest
import android.app.KeyguardManager
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.*
import android.view.LayoutInflater
import android.view.View
import android.view.WindowManager
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat

class AlarmActivity : AppCompatActivity() {

    private lateinit var tvCountdown: TextView
    private lateinit var btnCancelAlert: Button
    private lateinit var contactsContainer: LinearLayout
    private lateinit var tvContactsTitle: TextView

    private var vibrator: Vibrator? = null
    private val handler = Handler(Looper.getMainLooper())

    private var secondsRemaining = 30
    private var emergencyTriggered = false

    companion object {
        private const val SMS_PERMISSION_CODE = 101
    }

    private val countdownRunnable: Runnable = object : Runnable {

        override fun run() {

            if (secondsRemaining > 0) {

                tvCountdown.text = "Cancel in $secondsRemaining s"

                secondsRemaining--

                handler.postDelayed(this, 1000)

            } else {

                if (!emergencyTriggered) {

                    emergencyTriggered = true

                    handler.removeCallbacks(this)

                    checkPermissionAndSendSMS()

                    stopVibration()

                    showEmergencyContactsMode()
                }
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {

        super.onCreate(savedInstanceState)

        showOverLockScreen()

        setContentView(R.layout.activity_alarm)

        tvCountdown = findViewById(R.id.tvCountdown)
        btnCancelAlert = findViewById(R.id.btnCancelAlert)
        contactsContainer = findViewById(R.id.contactsContainer)
        tvContactsTitle = findViewById(R.id.tvContactsTitle)

        // Hide contacts initially
        tvContactsTitle.visibility = View.GONE
        contactsContainer.visibility = View.GONE

        btnCancelAlert.setOnClickListener {
            cancelAlert()
        }

        startVibration()

        SmsHelper.reset()

        handler.post(countdownRunnable)
    }

    override fun onDestroy() {

        super.onDestroy()

        handler.removeCallbacks(countdownRunnable)

        stopVibration()
    }

    // SMS
    private fun checkPermissionAndSendSMS() {

        if (
            ActivityCompat.checkSelfPermission(
                this,
                Manifest.permission.SEND_SMS
            ) != PackageManager.PERMISSION_GRANTED
        ) {

            ActivityCompat.requestPermissions(
                this,
                arrayOf(Manifest.permission.SEND_SMS),
                SMS_PERMISSION_CODE
            )

        } else {

            val link =
                MonitoringServiceInstance()?.lastLink
                    ?: "Location unavailable"

            SmsHelper.sendEmergencySMS(this, link)
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<String>,
        grantResults: IntArray
    ) {

        super.onRequestPermissionsResult(
            requestCode,
            permissions,
            grantResults
        )

        if (requestCode == SMS_PERMISSION_CODE) {

            if (
                grantResults.isNotEmpty() &&
                grantResults[0] == PackageManager.PERMISSION_GRANTED
            ) {

                val link =
                    MonitoringServiceInstance()?.lastLink
                        ?: "Location unavailable"

                SmsHelper.sendEmergencySMS(this, link)

            } else {

                Toast.makeText(
                    this,
                    "SMS permission denied!",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    private fun cancelAlert() {

        emergencyTriggered = true

        Toast.makeText(
            this,
            "Alert cancelled",
            Toast.LENGTH_SHORT
        ).show()

        handler.removeCallbacks(countdownRunnable)

        stopVibration()

        vibrator = null

        SmsHelper.cancelAlert()

        // ✅ STOP SERVICE ALARM
        MonitoringServiceInstance()?.cancelAlarm()

        finishAffinity()
    }

    private fun showOverLockScreen() {

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {

            setShowWhenLocked(true)

            setTurnScreenOn(true)

            val km =
                getSystemService(KEYGUARD_SERVICE)
                        as KeyguardManager

            km.requestDismissKeyguard(this, null)

        } else {

            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                        WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                        WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD or
                        WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
            )
        }

        window.addFlags(
            WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
        )
    }

    // Show emergency contacts
    private fun showEmergencyContactsMode() {

        tvCountdown.text = "🚨 HELP NEEDED"

        btnCancelAlert.visibility = View.GONE

        stopVibration()

        tvContactsTitle.visibility = View.VISIBLE

        contactsContainer.visibility = View.VISIBLE

        loadEmergencyContacts()
    }

    // Load emergency contacts
    private fun loadEmergencyContacts() {

        val contacts = ContactStorage.loadContacts(this)

        val inflater = LayoutInflater.from(this)

        contactsContainer.removeAllViews()

        if (contacts.isEmpty()) {

            val tv = TextView(this)

            tv.text = "No emergency contacts found"

            tv.setTextColor(android.graphics.Color.WHITE)

            tv.textSize = 16f

            contactsContainer.addView(tv)

            return
        }

        contacts.forEach { contact ->

            val view = inflater.inflate(
                R.layout.item_alarm_contact,
                contactsContainer,
                false
            )

            val tvName =
                view.findViewById<TextView>(R.id.tvContactName)

            val btnCall =
                view.findViewById<Button>(R.id.btnCall)

            tvName.text =
                "${contact.name} — ${contact.number}"

            btnCall.setOnClickListener {

                val intent = Intent(Intent.ACTION_DIAL)

                intent.data =
                    Uri.parse("tel:${contact.number}")

                startActivity(intent)
            }

            contactsContainer.addView(view)
        }
    }

    private fun startVibration() {

        vibrator =
            getSystemService(VIBRATOR_SERVICE) as Vibrator

        val pattern = longArrayOf(0, 500, 500)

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

    private fun stopVibration() {

        vibrator?.cancel()
    }
}