package com.majorproject.smartaccidentdetection

import android.os.Bundle
import android.widget.Button
import androidx.appcompat.app.AppCompatActivity

class SettingsActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // ✅ Correct layout
        setContentView(R.layout.activity_settings)

        setupBackButton()
    }

    // 🔙 Back button handler
    private fun setupBackButton() {

        val backBtn = findViewById<Button>(R.id.btnBackSettings)

        backBtn?.setOnClickListener {
            finish()   // Return to previous screen
        }
    }
}
