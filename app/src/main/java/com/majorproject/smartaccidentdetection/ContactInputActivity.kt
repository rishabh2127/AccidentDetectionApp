package com.majorproject.smartaccidentdetection

import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class ContactInputActivity : AppCompatActivity() {

    private var editIndex = -1

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_contact_input)

        val etName = findViewById<EditText>(R.id.etName)
        val etPhone = findViewById<EditText>(R.id.etPhone)
        val btnSave = findViewById<Button>(R.id.btnSaveContact)

        val contacts = ContactStorage.loadContacts(this)

        editIndex = intent.getIntExtra("index", -1)
        if (editIndex != -1 && editIndex < contacts.size) {
            val contact = contacts[editIndex]
            etName.setText(contact.name)
            etPhone.setText(contact.number)
        }

        btnSave.setOnClickListener {
            val name = etName.text.toString().trim()
            val phone = etPhone.text.toString().trim()

            if (name.isEmpty() || phone.isEmpty()) {
                Toast.makeText(this, "Enter name and number", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (editIndex == -1) {
                contacts.add(EmergencyContact(name, phone))
            } else {
                contacts[editIndex] = EmergencyContact(name, phone)
            }

            ContactStorage.saveContacts(this, contacts)
            Toast.makeText(this, "Contact saved 👍", Toast.LENGTH_SHORT).show()

            setResult(RESULT_OK) // Important to refresh parent activity
            finish()
        }
    }
}