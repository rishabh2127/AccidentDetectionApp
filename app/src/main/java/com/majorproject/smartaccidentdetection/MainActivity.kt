package com.majorproject.smartaccidentdetection

import android.Manifest
import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

class MainActivity : AppCompatActivity() {

    private var isMonitoring = false
    private val permissionCode = 100

    private lateinit var tvStatus: TextView
    private lateinit var btnStart: Button
    private lateinit var btnContacts: Button
    private lateinit var btnSettings: Button
    private lateinit var btnTestFirebase: Button

    // 🚨 SMS RECEIVER (REAL STATUS CHECK)
    private val smsSentReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {

            when (resultCode) {

                Activity.RESULT_OK ->
                    Toast.makeText(context, "SMS SENT SUCCESS ✅", Toast.LENGTH_SHORT).show()

                else ->
                    Toast.makeText(context, "SMS FAILED ❌ (blocked or SIM issue)", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        tvStatus = findViewById(R.id.tvStatus)
        btnStart = findViewById(R.id.btnToggleMonitoring)
        btnContacts = findViewById(R.id.btnContacts)
        btnSettings = findViewById(R.id.btnSettings)
        btnTestFirebase = findViewById(R.id.btnTestFirebase)

        requestRequiredPermissions()

        // 🚨 REGISTER SMS RECEIVER (IMPORTANT)
        registerReceiver(
            smsSentReceiver,
            IntentFilter("SMS_SENT"),
            RECEIVER_NOT_EXPORTED
        )

        btnStart.setOnClickListener {

            if (!hasAllPermissions()) {
                Toast.makeText(this, "Grant all permissions first", Toast.LENGTH_LONG).show()
                requestRequiredPermissions()
                return@setOnClickListener
            }

            if (isMonitoring) stopMonitoringService()
            else startMonitoringService()
        }

        btnTestFirebase.setOnClickListener {
            FirebaseHelper.saveAccident(28.6139, 77.2090)
            Toast.makeText(this, "Test Accident Sent 🚨", Toast.LENGTH_SHORT).show()
        }

        btnContacts.setOnClickListener {
            startActivity(Intent(this, EmergencyContactsActivity::class.java))
        }

        btnSettings.setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
        }
    }

    private fun getRequiredPermissions(): List<String> {
        val list = mutableListOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.SEND_SMS,
            Manifest.permission.CALL_PHONE
        )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            list.add(Manifest.permission.POST_NOTIFICATIONS)
        }

        return list
    }

    private fun requestRequiredPermissions() {
        val notGranted = getRequiredPermissions().filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }

        if (notGranted.isNotEmpty()) {
            ActivityCompat.requestPermissions(this, notGranted.toTypedArray(), permissionCode)
        }
    }

    private fun hasAllPermissions(): Boolean {
        return getRequiredPermissions().all {
            ContextCompat.checkSelfPermission(this, it) == PackageManager.PERMISSION_GRANTED
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)

        if (requestCode == permissionCode) {

            if (grantResults.isNotEmpty() &&
                grantResults.all { it == PackageManager.PERMISSION_GRANTED }
            ) {
                Toast.makeText(this, "Permissions granted ✅", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, "Enable permissions in settings", Toast.LENGTH_LONG).show()
                openAppSettings()
            }
        }
    }

    private fun openAppSettings() {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
        intent.data = Uri.fromParts("package", packageName, null)
        startActivity(intent)
    }

    private fun startMonitoringService() {
        val intent = Intent(this, MonitoringService::class.java)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(intent)
        } else {
            startService(intent)
        }

        isMonitoring = true
        tvStatus.text = "Monitoring: ON"
        btnStart.text = "Stop Monitoring"

        Toast.makeText(this, "Monitoring Started 🚗", Toast.LENGTH_SHORT).show()
    }

    private fun stopMonitoringService() {
        stopService(Intent(this, MonitoringService::class.java))

        isMonitoring = false
        tvStatus.text = "Monitoring: OFF"
        btnStart.text = "Start Monitoring"

        Toast.makeText(this, "Monitoring Stopped", Toast.LENGTH_SHORT).show()
    }

    // 🚨 UNREGISTER RECEIVER (IMPORTANT CLEANUP)
    override fun onDestroy() {
        super.onDestroy()
        unregisterReceiver(smsSentReceiver)
    }
}