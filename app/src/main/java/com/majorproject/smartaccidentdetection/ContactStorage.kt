package com.majorproject.smartaccidentdetection

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

object ContactStorage {

    private const val PREF_NAME = "EmergencyContacts"
    private const val KEY_CONTACTS = "contacts"

    fun loadContacts(context: Context): MutableList<EmergencyContact> {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val json = prefs.getString(KEY_CONTACTS, null) ?: return mutableListOf()

        val list = mutableListOf<EmergencyContact>()
        val array = JSONArray(json)

        for (i in 0 until array.length()) {
            val obj = array.getJSONObject(i)

            val name = obj.getString("name")
            val rawNumber = obj.getString("number")

            val formattedNumber = formatNumber(rawNumber)

            list.add(EmergencyContact(name, formattedNumber))
        }

        return list
    }

    fun saveContacts(context: Context, contacts: List<EmergencyContact>) {
        val array = JSONArray()

        contacts.forEach {
            val obj = JSONObject()

            val formattedNumber = formatNumber(it.number)

            obj.put("name", it.name)
            obj.put("number", formattedNumber)

            array.put(obj)
        }

        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_CONTACTS, array.toString()).apply()
    }

    // 🔥 IMPORTANT: Normalize phone numbers
    private fun formatNumber(number: String): String {

        var num = number.trim()

        // Remove spaces, dashes, etc.
        num = num.replace("\\s".toRegex(), "")
        num = num.replace("-", "")

        // If already in + format, return
        if (num.startsWith("+")) return num

        // If starts with 0 → remove it
        if (num.startsWith("0")) {
            num = num.substring(1)
        }

        // If 10 digits → assume India and add +91
        if (num.length == 10) {
            return "+91$num"
        }

        // Fallback
        return num
    }
}