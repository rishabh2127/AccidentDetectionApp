package com.majorproject.smartaccidentdetection

import android.util.Log
import com.google.firebase.database.FirebaseDatabase

object FirebaseHelper {

    private val db = FirebaseDatabase.getInstance().reference

    fun saveAccident(lat: Double, lon: Double) {

        Log.d("FIREBASE", "saveAccident CALLED lat=$lat lon=$lon")

        val id = db.child("incidents").push().key

        if (id == null) {
            Log.e("FIREBASE", "ID generation failed")
            return
        }

        val data = mapOf(
            "latitude" to lat,
            "longitude" to lon,
            "time" to System.currentTimeMillis()
        )

        Log.d("FIREBASE", "WRITING DATA: $data")

        db.child("incidents").child(id).setValue(data)
            .addOnSuccessListener {
                Log.d("FIREBASE", "DATA SAVED SUCCESSFULLY")
            }
            .addOnFailureListener { e ->
                Log.e("FIREBASE", "SAVE FAILED: ${e.message}")
            }
    }
}