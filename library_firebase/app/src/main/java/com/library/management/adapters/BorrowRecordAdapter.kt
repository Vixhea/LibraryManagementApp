package com.library.management.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.library.management.R
import com.library.management.models.BorrowRecord

class BorrowRecordAdapter(
    private val listener: OnBorrowRecordClickListener
) : RecyclerView.Adapter<BorrowRecordAdapter.BorrowViewHolder>() {

    private var records: List<BorrowRecord> = ArrayList()

    interface OnBorrowRecordClickListener {
        fun onReturnClick(record: BorrowRecord)
        fun onMarkFinePaid(record: BorrowRecord) {

        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        BorrowViewHolder(LayoutInflater.from(parent.context).inflate(R.layout.item_borrow_record, parent, false))

    override fun onBindViewHolder(holder: BorrowViewHolder, position: Int) = holder.bind(records[position])
    override fun getItemCount() = records.size

    fun setRecords(records: List<BorrowRecord>?) {
        this.records = records ?: ArrayList()
        notifyDataSetChanged()
    }

    inner class BorrowViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val tvBookTitle     = itemView.findViewById<TextView>(R.id.tv_borrow_book_title)
        private val tvUserName      = itemView.findViewById<TextView>(R.id.tv_borrow_user_name)
        private val tvBorrowDate    = itemView.findViewById<TextView>(R.id.tv_borrow_date)
        private val tvExpected      = itemView.findViewById<TextView>(R.id.tv_expected_return)
        private val tvStatus        = itemView.findViewById<TextView>(R.id.tv_borrow_status)
        private val btnReturn       = itemView.findViewById<Button>(R.id.btn_return_book)
        private val statusIndicator = itemView.findViewById<View>(R.id.status_indicator)
        private val tvFine          = itemView.findViewById<TextView>(R.id.tv_fine_amount)
        private val btnMarkPaid     = itemView.findViewById<Button>(R.id.btn_mark_fine_paid)

        init {
            btnReturn.setOnClickListener {
                val pos = adapterPosition
                if (pos != RecyclerView.NO_POSITION) listener.onReturnClick(records[pos])
            }
            btnMarkPaid.setOnClickListener {
                val pos = adapterPosition
                if (pos != RecyclerView.NO_POSITION) listener.onMarkFinePaid(records[pos])
            }
        }

        fun bind(record: BorrowRecord) {
            tvBookTitle.text  = record.bookTitle
            tvUserName.text   = "Borrower: ${record.userName}"
            tvBorrowDate.text = "Borrowed: ${record.getBorrowDateFormatted()}"
            tvExpected.text   = "Due: ${record.getExpectedReturnDateFormatted()}"

            val currentFine = if (record.status == "BORROWED") record.calculateFine() else record.fineAmount
            tvStatus.text = when {
                record.status == "RETURNED" -> "RETURNED"
                record.isOverdue()          -> "OVERDUE"
                else                        -> "BORROWED"
            }

            val (color, showReturn) = when {
                record.status == "RETURNED" -> Pair(itemView.context.getColor(android.R.color.holo_green_dark), false)
                record.isOverdue()          -> Pair(itemView.context.getColor(android.R.color.holo_red_dark), true)
                else                        -> Pair(itemView.context.getColor(android.R.color.holo_orange_dark), true)
            }
            statusIndicator?.setBackgroundColor(color)
            btnReturn.visibility = if (showReturn) View.VISIBLE else View.GONE

            if (currentFine > 0) {
                tvFine.visibility = View.VISIBLE
                val paidStr = if (record.finePaid) " ✓ Paid" else " (Unpaid)"
                tvFine.text = "Fine: $${"%.2f".format(currentFine)}$paidStr"
                tvFine.setTextColor(itemView.context.getColor(
                    if (record.finePaid) android.R.color.holo_green_dark else android.R.color.holo_red_dark
                ))
                btnMarkPaid.visibility = if (!record.finePaid && record.status == "RETURNED") View.VISIBLE else View.GONE
            } else {
                tvFine.visibility      = View.GONE
                btnMarkPaid.visibility = View.GONE
            }
        }
    }
}