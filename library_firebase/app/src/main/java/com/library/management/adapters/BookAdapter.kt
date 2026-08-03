package com.library.management.adapters

import android.graphics.drawable.Drawable
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.RatingBar
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.library.management.R
import com.library.management.models.Book
import java.net.URL

class BookAdapter(
    private val listener: OnBookClickListener,
    private val isAdminMode: Boolean,
    private val layoutType: LayoutType = LayoutType.STANDARD
) : RecyclerView.Adapter<BookAdapter.BookViewHolder>() {

    private var books: List<Book> = ArrayList()

    enum class LayoutType { STANDARD, CATEGORY }

    interface OnBookClickListener {
        fun onBookClick(book: Book)
        fun onEditClick(book: Book)
        fun onDeleteClick(book: Book)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): BookViewHolder {
        val layoutId = when (layoutType) {
            LayoutType.STANDARD -> R.layout.item_book
            LayoutType.CATEGORY -> R.layout.item_book_category
        }
        return BookViewHolder(LayoutInflater.from(parent.context).inflate(layoutId, parent, false))
    }

    override fun onBindViewHolder(holder: BookViewHolder, position: Int) = holder.bind(books[position])
    override fun getItemCount() = books.size

    fun setBooks(books: List<Book>?) {
        this.books = books ?: ArrayList()
        notifyDataSetChanged()
    }

    fun updateBook(book: Book) {
        for (i in books.indices) {
            if (books[i].bookId == book.bookId) {
                val m = books.toMutableList(); m[i] = book; books = m
                notifyItemChanged(i); break
            }
        }
    }

    inner class BookViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val tvTitle:        TextView   = itemView.findViewById(R.id.tv_book_title)
        private val tvAuthor:       TextView   = itemView.findViewById(R.id.tv_book_author)
        private val tvCategory:     TextView   = itemView.findViewById(R.id.tv_book_category)
        private val tvAvailability: TextView   = itemView.findViewById(R.id.tv_book_availability)
        private val ivEdit:         ImageView? = itemView.findViewById(R.id.iv_edit_book)
        private val ivDelete:       ImageView? = itemView.findViewById(R.id.iv_delete_book)
        private val availIndicator: View?      = itemView.findViewById(R.id.availability_indicator)
        private val ivBookCover:    ImageView  = itemView.findViewById(R.id.iv_book_cover)
        private val tvLowStock:     TextView?  = itemView.findViewById(R.id.tv_low_stock_badge)
        private val ratingBar:      RatingBar? = itemView.findViewById(R.id.rating_bar_small)
        private val tvRating:       TextView?  = itemView.findViewById(R.id.tv_rating_small)

        init {
            itemView.setOnClickListener {
                val pos = adapterPosition
                if (pos != RecyclerView.NO_POSITION) listener.onBookClick(books[pos])
            }
            ivEdit?.setOnClickListener {
                val pos = adapterPosition
                if (pos != RecyclerView.NO_POSITION) listener.onEditClick(books[pos])
            }
            ivDelete?.setOnClickListener {
                val pos = adapterPosition
                if (pos != RecyclerView.NO_POSITION) listener.onDeleteClick(books[pos])
            }
        }

        fun bind(book: Book) {
            tvTitle.text    = book.title
            tvAuthor.text   = "By ${book.author}"
            tvCategory.text = book.category

            when (layoutType) {
                LayoutType.STANDARD -> tvAvailability.text = "${book.availableQuantity} / ${book.quantity} available"
                LayoutType.CATEGORY -> tvAvailability.text = book.availableQuantity.toString()
            }

            loadBookCover(book.coverImageUrl)

            // Low stock badge
            tvLowStock?.visibility = if (book.isLowStock()) View.VISIBLE else View.GONE

            // Rating
            if (book.ratingCount > 0) {
                ratingBar?.visibility = View.VISIBLE
                tvRating?.visibility  = View.VISIBLE
                ratingBar?.rating     = book.averageRating
                tvRating?.text        = "${"%.1f".format(book.averageRating)} (${book.ratingCount})"
            } else {
                ratingBar?.visibility = View.GONE
                tvRating?.visibility  = View.GONE
            }

            availIndicator?.let {
                val color = when {
                    book.availableQuantity == 0 -> itemView.context.getColor(android.R.color.holo_red_dark)
                    book.availableQuantity <= 2 -> itemView.context.getColor(android.R.color.holo_orange_dark)
                    else -> itemView.context.getColor(android.R.color.holo_green_dark)
                }
                when (layoutType) {
                    LayoutType.STANDARD -> it.setBackgroundColor(color)
                    LayoutType.CATEGORY -> {
                        it.background = when {
                            book.availableQuantity == 0 -> itemView.context.getDrawable(R.drawable.stat_circle_red)
                            book.availableQuantity <= 2 -> itemView.context.getDrawable(android.R.drawable.presence_away)
                            else -> itemView.context.getDrawable(R.drawable.stat_circle_teal)
                        }
                    }
                }
            }

            val vis = if (isAdminMode) View.VISIBLE else View.GONE
            ivEdit?.visibility   = vis
            ivDelete?.visibility = vis
        }

        private fun loadBookCover(imageUrl: String?) {
            if (imageUrl.isNullOrEmpty()) { ivBookCover.setImageResource(android.R.drawable.ic_menu_gallery); return }
            Thread {
                try {
                    val drawable = Drawable.createFromStream(URL(imageUrl).openStream(), "book_cover")
                    itemView.post {
                        if (drawable != null) ivBookCover.setImageDrawable(drawable)
                        else ivBookCover.setImageResource(android.R.drawable.ic_menu_gallery)
                    }
                } catch (e: Exception) {
                    itemView.post { ivBookCover.setImageResource(android.R.drawable.ic_menu_gallery) }
                }
            }.start()
        }
    }
}