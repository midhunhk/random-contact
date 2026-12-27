package com.ae.apps.randomcontact.adapters

import android.annotation.SuppressLint
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.RadioButton
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.ae.apps.lib.common.models.ContactLabel
import com.ae.apps.randomcontact.R

/** Lists the labels of the address book, one of which can be selected. */
class LabelRecyclerAdapter(
    private val onLabelSelected: (ContactLabel) -> Unit
) : RecyclerView.Adapter<LabelRecyclerAdapter.ViewHolder>() {

    private var labels: List<ContactLabel> = emptyList()
    private var selectedLabelId: String? = null
    private var showAccounts = false

    @SuppressLint("NotifyDataSetChanged")
    fun setLabels(labels: List<ContactLabel>) {
        this.labels = labels
        // Labels of different accounts can have the same title
        showAccounts = labels.distinctBy { it.accountName }.size > 1
        notifyDataSetChanged()
    }

    /** @param labelId the selected label, or null when something else is selected */
    @SuppressLint("NotifyDataSetChanged")
    fun setSelectedLabelId(labelId: String?) {
        selectedLabelId = labelId
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder =
        ViewHolder(LayoutInflater.from(parent.context).inflate(R.layout.contact_label_item, parent, false))

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val label = labels[position]
        val members = holder.itemView.resources.getQuantityString(
            R.plurals.str_label_members, label.memberCount, label.memberCount
        )
        holder.radioButton.text = label.title
        holder.radioButton.isChecked = label.id == selectedLabelId
        holder.details.text = listOfNotNull(members, label.accountName.takeIf { showAccounts }).joinToString(" · ")

        holder.radioButton.setOnClickListener { onLabelSelected(label) }
        holder.itemView.setOnClickListener { onLabelSelected(label) }
    }

    override fun getItemCount(): Int = labels.size

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val radioButton: RadioButton = view.findViewById(R.id.radioLabel)
        val details: TextView = view.findViewById(R.id.txtLabelDetails)
    }
}
