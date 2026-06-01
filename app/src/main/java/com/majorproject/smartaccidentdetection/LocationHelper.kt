package com.majorproject.smartaccidentdetection

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.util.Log
import androidx.core.app.ActivityCompat
import com.google.android.gms.location.*

class LocationHelper(private val context: Context) {

    private val fusedLocationClient =
        LocationServices.getFusedLocationProviderClient(context)

    @SuppressLint("MissingPermission")
    fun getLocation(callback: (AppLocationResult?) -> Unit) {

        val hasPermission =
            ActivityCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED

        if (!hasPermission) {
            Log.e("LOCATION", "Permission not granted")
            callback(null)
            return
        }

        try {

            val request = LocationRequest.Builder(
                Priority.PRIORITY_HIGH_ACCURACY,
                2000
            )
                .setMaxUpdates(1)
                .build()

            val locationCallback = object : LocationCallback() {

                override fun onLocationResult(result: LocationResult) {

                    val loc = result.lastLocation

                    if (loc != null) {

                        Log.d("LOCATION", "Fresh location received")

                        val link =
                            "https://maps.google.com/?q=${loc.latitude},${loc.longitude}"

                        callback(
                            AppLocationResult(
                                loc.latitude,
                                loc.longitude,
                                link
                            )
                        )

                    } else {

                        Log.e("LOCATION", "Fresh location null, trying lastLocation")

                        // 🔥 FALLBACK (IMPORTANT FIX)
                        fusedLocationClient.lastLocation
                            .addOnSuccessListener { lastLoc ->

                                if (lastLoc != null) {

                                    val link =
                                        "https://maps.google.com/?q=${lastLoc.latitude},${lastLoc.longitude}"

                                    callback(
                                        AppLocationResult(
                                            lastLoc.latitude,
                                            lastLoc.longitude,
                                            link
                                        )
                                    )

                                } else {
                                    Log.e("LOCATION", "Last location also null")
                                    callback(null)
                                }
                            }
                            .addOnFailureListener {
                                Log.e("LOCATION", "Last location failed: ${it.message}")
                                callback(null)
                            }
                    }

                    fusedLocationClient.removeLocationUpdates(this)
                }
            }

            fusedLocationClient.requestLocationUpdates(
                request,
                locationCallback,
                context.mainLooper
            )

        } catch (e: Exception) {
            Log.e("LOCATION", "Exception: ${e.message}")
            callback(null)
        }
    }
}