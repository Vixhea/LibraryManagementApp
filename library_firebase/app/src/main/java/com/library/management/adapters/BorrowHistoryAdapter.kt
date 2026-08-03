package com.library.management.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.library.management.R
import com.library.management.models.BorrowRecord

class BorrowHistoryAdapter : RecyclerView.Adapter<BorrowHistoryAdapter.HistoryViewHolder>() {

    private var records: List<BorrowRecord> = ArrayList()

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): HistoryViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_borrow_history, parent, false)
        return HistoryViewHolder(view)
    }

    override fun onBindViewHolder(holder: HistoryViewHolder, position: Int) {
        val record = records[position]
        holder.bind(record)
    }

    override fun getItemCount(): Int = records.size

    fun setRecords(records: List<BorrowRecord>?) {
        this.records = records ?: ArrayList()
        notifyDataSetChanged()
    }

    class HistoryViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val tvBookTitle: TextView = itemView.findViewById(R.id.tv_history_book_title)
        private val tvUserName: TextView = itemView.findViewById(R.id.tv_history_user_name)
        private val tvBorrowDate: TextView = itemView.findViewById(R.id.tv_history_borrow_date)
        private val tvReturnDate: TextView = itemView.findViewById(R.id.tv_history_return_date)
        private val tvStatus: TextView = itemView.findViewById(R.id.tv_history_status)
        private val statusIndicator: View? = itemView.findViewById(R.id.history_status_indicator)

        fun bind(record: BorrowRecord) {
            tvBookTitle.text = record.bookTitle
            tvUserName.text = record.userName
            tvBorrowDate.text = "Borrowed: ${record.getBorrowDateFormatted()}"

            // Show return date or expected return date
            tvReturnDate.text = if (record.status == "RETURNED") {
                "Returned: ${record.getReturnDateFormatted()}"
            } else {
                "Due: ${record.getExpectedReturnDateFormatted()}"
            }

            // Set status
            val status = if (record.isOverdue()) "OVERDUE" else record.status
            tvStatus.text = status

            // Set status color
            val color = when {
                record.status == "RETURNED" -> itemView.context.getColor(android.R.color.holo_green_dark)
                record.isOverdue() -> itemView.context.getColor(android.R.color.holo_red_dark)
                else -> itemView.context.getColor(android.R.color.holo_orange_dark)
            }

            statusIndicator?.setBackgroundColor(color)
            tvStatus.setTextColor(color)
        }
    }
}
