package com.majorproject.smartaccidentdetection

import android.location.Location

object SpeedDetector {

    fun getSpeed(location: Location): Float {

        return location.speed * 3.6f
    }
}