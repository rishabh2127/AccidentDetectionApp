package com.majorproject.smartaccidentdetection

import android.app.KeyguardManager
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import android.widget.Button
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

class EmergencyContactsActivity : AppCompatActivity() {

    private lateinit var contacts: MutableList<EmergencyContact>
    private lateinit var adapter: ContactsAdapter

    private var isEmergencyMode = false // 🔥 NEW FLAG

    private val contactResultLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
            refreshContacts()
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_emergency_contacts)

        // 🔥 Check if opened from accident
        isEmergencyMode = intent.getBooleanExtra("EMERGENCY_MODE", false)

        if (isEmergencyMode) {
            showOverLockScreen()
        }

        contacts = ContactStorage.loadContacts(this)

        val recycler = findViewById<RecyclerView>(R.id.recyclerContacts)

        adapter = ContactsAdapter(
            contacts,

            // ✏️ Disable edit in emergency mode
            onEdit = { position ->
                if (!isEmergencyMode) editContact(position)
            },

            // ❌ Disable delete in emergency mode
            onDelete = { position ->
                if (!isEmergencyMode) deleteContact(position)
            },

            // ☎️ NEW: Call button
            onCall = { contact ->
                val intent = Intent(Intent.ACTION_DIAL)
                intent.data = Uri.parse("tel:${contact.number}")
                startActivity(intent)
            }
        )

        recycler.layoutManager = LinearLayoutManager(this)
        recycler.adapter = adapter

        // 🔙 Back button
        findViewById<Button>(R.id.btnBackContacts).setOnClickListener {
            finish()
        }

        // ➕ Add contact disabled in emergency
        findViewById<Button>(R.id.btnAddContact).apply {
            if (isEmergencyMode) {
                isEnabled = false
                alpha = 0.5f
            } else {
                setOnClickListener {
                    val intent = Intent(this@EmergencyContactsActivity, ContactInputActivity::class.java)
                    contactResultLauncher.launch(intent)
                }
            }
        }
    }

    // 🔒 SHOW OVER LOCK SCREEN
    private fun showOverLockScreen() {

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)

            val km = getSystemService(KEYGUARD_SERVICE) as KeyguardManager
            km.requestDismissKeyguard(this, null)

        } else {
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                        WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                        WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD or
                        WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
            )
        }
    }

    // ✏️ Edit contact
    private fun editContact(position: Int) {
        val intent = Intent(this, ContactInputActivity::class.java)
        intent.putExtra("index", position)
        contactResultLauncher.launch(intent)
    }

    // ❌ Delete contact
    private fun deleteContact(position: Int) {
        if (position < contacts.size) {
            contacts.removeAt(position)
            ContactStorage.saveContacts(this, contacts)

            adapter.notifyItemRemoved(position)
            adapter.notifyItemRangeChanged(position, contacts.size)
        }
    }

    // 🔄 Refresh contacts
    private fun refreshContacts() {
        contacts.clear()
        contacts.addAll(ContactStorage.loadContacts(this))
        adapter.notifyDataSetChanged()
    }
}