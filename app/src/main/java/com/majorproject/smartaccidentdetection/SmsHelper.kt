package com.majorproject.smartaccidentdetection

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.telephony.SmsManager
import android.widget.Toast
import androidx.core.app.ActivityCompat

object SmsHelper {

    private var isCancelled = false
    private var isSmsSent = false

    fun reset() {

        isCancelled = false

        isSmsSent = false
    }

    fun cancelAlert() {

        isCancelled = true
    }

    // SEND EMERGENCY SMS
    fun sendEmergencySMS(
        context: Context,
        locationLink: String
    ) {

        // Prevent duplicate SMS
        if (isCancelled || isSmsSent) {
            return
        }

        // Permission check
        if (
            ActivityCompat.checkSelfPermission(
                context,
                Manifest.permission.SEND_SMS
            ) != PackageManager.PERMISSION_GRANTED
        ) {

            Toast.makeText(
                context,
                "SMS permission not granted",
                Toast.LENGTH_SHORT
            ).show()

            return
        }

        val contacts =
            ContactStorage.loadContacts(context)

        if (contacts.isEmpty()) {

            Toast.makeText(
                context,
                "No contacts saved",
                Toast.LENGTH_SHORT
            ).show()

            return
        }

        val message = """
🚨 ACCIDENT DETECTED

📍 Live Location:
$locationLink

Please check immediately.
        """.trimIndent()

        try {

            val smsManager =
                context.getSystemService(
                    SmsManager::class.java
                )

            contacts.forEachIndexed { index, contact ->

                if (isCancelled) {
                    return
                }

                val number =
                    contact.number.trim()

                if (number.isEmpty()) {
                    return@forEachIndexed
                }

                val sentIntent = PendingIntent.getBroadcast(
                    context,
                    index,
                    Intent("SMS_SENT"),
                    PendingIntent.FLAG_UPDATE_CURRENT or
                            PendingIntent.FLAG_IMMUTABLE
                )

                val deliveredIntent = PendingIntent.getBroadcast(
                    context,
                    index + 1000,
                    Intent("SMS_DELIVERED"),
                    PendingIntent.FLAG_UPDATE_CURRENT or
                            PendingIntent.FLAG_IMMUTABLE
                )

                val parts =
                    smsManager.divideMessage(message)

                val sentIntents =
                    ArrayList<PendingIntent>()

                val deliveredIntents =
                    ArrayList<PendingIntent>()

                repeat(parts.size) {

                    sentIntents.add(sentIntent)

                    deliveredIntents.add(deliveredIntent)
                }

                smsManager.sendMultipartTextMessage(
                    number,
                    null,
                    parts,
                    sentIntents,
                    deliveredIntents
                )
            }

            isSmsSent = true

            // STOP ALARM AFTER SMS SENT
            MonitoringServiceInstance()?.cancelAlarm()

            Toast.makeText(
                context,
                "Emergency SMS sent ✅",
                Toast.LENGTH_SHORT
            ).show()

        } catch (e: Exception) {

            Toast.makeText(
                context,
                "SMS failed: ${e.message}",
                Toast.LENGTH_LONG
            ).show()
        }
    }
}