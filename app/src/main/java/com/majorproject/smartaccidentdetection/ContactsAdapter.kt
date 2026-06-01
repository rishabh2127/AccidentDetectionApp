package com.majorproject.smartaccidentdetection

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class ContactsAdapter(
    private val contacts: MutableList<EmergencyContact>,
    private val onEdit: (Int) -> Unit,
    private val onDelete: (Int) -> Unit,
    private val onCall: ((EmergencyContact) -> Unit)? = null, // 🔥 NEW
    private val isEmergencyMode: Boolean = false // 🔥 NEW
) : RecyclerView.Adapter<ContactsAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {

        val tvName: TextView = view.findViewById(R.id.tvName)
        val tvPhone: TextView = view.findViewById(R.id.tvPhone)

        val btnEdit: Button = view.findViewById(R.id.btnEdit)
        val btnDelete: Button = view.findViewById(R.id.btnDelete)

        val btnCall: Button? = view.findViewById(R.id.btnCall) // 🔥 optional
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {

        val view = LayoutInflater
            .from(parent.context)
            .inflate(R.layout.item_contacts, parent, false)

        return ViewHolder(view)
    }

    override fun getItemCount(): Int = contacts.size

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {

        val contact = contacts[position]

        holder.tvName.text = contact.name
        holder.tvPhone.text = contact.number

        // =========================
        // ✏️ EDIT BUTTON
        // =========================
        if (isEmergencyMode) {
            holder.btnEdit.visibility = View.GONE
        } else {
            holder.btnEdit.visibility = View.VISIBLE
            holder.btnEdit.setOnClickListener {
                val pos = holder.adapterPosition
                if (pos != RecyclerView.NO_POSITION) {
                    onEdit(pos)
                }
            }
        }

        // =========================
        // ❌ DELETE BUTTON
        // =========================
        if (isEmergencyMode) {
            holder.btnDelete.visibility = View.GONE
        } else {
            holder.btnDelete.visibility = View.VISIBLE
            holder.btnDelete.setOnClickListener {
                val pos = holder.adapterPosition
                if (pos != RecyclerView.NO_POSITION) {
                    onDelete(pos)
                }
            }
        }

        // =========================
        // ☎️ CALL BUTTON (NEW)
        // =========================
        holder.btnCall?.let { button ->

            if (onCall != null) {
                button.visibility = View.VISIBLE

                button.setOnClickListener {
                    onCall.invoke(contact)
                }
            } else {
                button.visibility = View.GONE
            }
        }
    }
}