package com.ae.apps.randomcontact.adapters

import android.annotation.SuppressLint
import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.ae.apps.lib.common.models.PhoneNumber
import com.ae.apps.lib.common.utils.dialNumber
import com.ae.apps.lib.common.utils.textNumber
import com.ae.apps.randomcontact.R
import com.ae.apps.randomcontact.utils.showIfFailed
import com.ae.apps.randomcontact.utils.showWhatsAppChat

/**
 *
 */
class ContactDetailsRecyclerAdapter(
    private var items: List<PhoneNumber>,
    private var context: Context,
    private val layoutResourceId: Int,
    private val enableWhatsAppIntegration: Boolean = false
):
    RecyclerView.Adapter<ContactDetailsRecyclerAdapter.ViewHolder>() {

    @SuppressLint("NotifyDataSetChanged")
    fun setList(items: List<PhoneNumber>) {
        this.items = items
        notifyDataSetChanged()
    }

    override fun getItemCount(): Int = items.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(layoutResourceId, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val phoneNumber = items[position]
        val contactNo = phoneNumber.number

        holder.contactNumber.text = contactNo
        holder.contactPhoneType.text = phoneNumber.type

        if(enableWhatsAppIntegration){
            holder.btnWhatsAppMessage.visibility = View.VISIBLE
        } else {
            holder.btnWhatsAppMessage.visibility = View.GONE
        }

        holder.btnCall.setOnClickListener {
            context.showIfFailed(context.dialNumber(contactNo))
        }
        holder.btnText.setOnClickListener {
            context.showIfFailed(context.textNumber(contactNo))
        }
        holder.btnWhatsAppMessage.setOnClickListener {
            context.showWhatsAppChat(contactNo)
        }
    }

    class ViewHolder(item: View) : RecyclerView.ViewHolder(item) {
        val contactNumber: TextView = item.findViewById(R.id.txtContactNumber)
        val contactPhoneType: TextView = item.findViewById(R.id.txtPhoneType)
        val btnCall:View = item.findViewById(R.id.btnCall)
        val btnText:View = item.findViewById(R.id.btnText)
        val btnWhatsAppMessage:View = item.findViewById(R.id.btnWhatsAppMessage)
    }
}