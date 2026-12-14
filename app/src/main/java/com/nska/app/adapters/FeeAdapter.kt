package com.nska.app.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.nska.app.R
import com.nska.app.models.FeeRecord

class FeeAdapter(
    private var feeList: List<FeeRecord>,
    private val onToggleStatusClick: (FeeRecord) -> Unit
) : RecyclerView.Adapter<FeeAdapter.FeeViewHolder>() {

    inner class FeeViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvCodeMonth: TextView = itemView.findViewById(R.id.tvFeeCodeMonth)
        val tvStatus: TextView = itemView.findViewById(R.id.tvFeeStatus)
        val tvStudentName: TextView = itemView.findViewById(R.id.tvFeeStudentName)
        val tvAmountDate: TextView = itemView.findViewById(R.id.tvFeeAmountDate)
        val btnToggleStatus: Button = itemView.findViewById(R.id.btnToggleFeeStatus)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): FeeViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_fee, parent, false)
        return FeeViewHolder(view)
    }

    override fun onBindViewHolder(holder: FeeViewHolder, position: Int) {
        val record = feeList[position]
        val context = holder.itemView.context

        val monthText = if (record.monthLabel.isNotBlank()) record.monthLabel else "General"
        holder.tvCodeMonth.text = "${record.studentCode} • $monthText"
        holder.tvStudentName.text = record.studentName

        val isPaid = record.status.equals("Paid", ignoreCase = true)
        holder.tvStatus.text = if (isPaid) "Paid" else "Unpaid"
        holder.tvStatus.setTextColor(
            ContextCompat.getColor(
                context,
                if (isPaid) R.color.nska_text_white else R.color.nska_red_bright
            )
        )

        val amountText = if (record.amount.isNotBlank()) "Amount: ${record.amount}" else "Amount: Not Set"
        val dateSuffix = if (isPaid && record.paidDate.isNotBlank()) " • Paid: ${record.paidDate}" else ""
        holder.tvAmountDate.text = "$amountText$dateSuffix"

        holder.btnToggleStatus.text = if (isPaid) "Mark Unpaid" else "Mark Paid"
        holder.btnToggleStatus.setOnClickListener { onToggleStatusClick(record) }
    }

    override fun getItemCount(): Int = feeList.size

    fun updateList(newList: List<FeeRecord>) {
        feeList = newList
        notifyDataSetChanged()
    }
}
