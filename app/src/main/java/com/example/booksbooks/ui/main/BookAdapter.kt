package com.example.booksbooks.ui.main

import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.booksbooks.R
import com.example.booksbooks.data.local.Book
import com.example.booksbooks.databinding.ItemBookBinding
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

class BookAdapter(
    private val onClick: (Book) -> Unit
) : ListAdapter<Book, BookAdapter.VH>(DIFF) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val inflater = LayoutInflater.from(parent.context)
        return VH(ItemBookBinding.inflate(inflater, parent, false))
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        holder.bind(getItem(position))
    }

    inner class VH(private val binding: ItemBookBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(book: Book) {
            val ctx = binding.root.context

            binding.textTitle.text = book.title
            binding.textAuthor.text = book.author.ifBlank { "—" }

            bindStatusChip(book.status)
            bindRating(book.rating)
            bindProgress(book)

            Glide.with(binding.imageCover)
                .load(book.coverUrl)
                .placeholder(R.drawable.ic_book_placeholder)
                .error(R.drawable.ic_book_placeholder)
                .into(binding.imageCover)

            binding.root.setOnClickListener { onClick(book) }
        }

        private fun bindStatusChip(status: String) {
            val ctx = binding.root.context
            val (labelRes, bgRes, fgRes) = when (status) {
                Book.STATUS_READING ->
                    Triple(R.string.tab_reading, R.color.status_reading_bg, R.color.status_reading_fg)
                Book.STATUS_FINISHED ->
                    Triple(R.string.tab_finished, R.color.status_finished_bg, R.color.status_finished_fg)
                else ->
                    Triple(R.string.tab_wishlist, R.color.status_wishlist_bg, R.color.status_wishlist_fg)
            }
            binding.chipStatus.text = ctx.getString(labelRes)
            binding.chipStatus.backgroundTintList =
                ColorStateList.valueOf(ContextCompat.getColor(ctx, bgRes))
            binding.chipStatus.setTextColor(ContextCompat.getColor(ctx, fgRes))
        }

        private fun bindRating(rating: Float) {
            if (rating > 0f) {
                binding.ratingBar.visibility = View.VISIBLE
                binding.ratingBar.rating = rating
            } else {
                binding.ratingBar.visibility = View.GONE
            }
        }

        private fun bindProgress(book: Book) {
            val ctx = binding.root.context
            when (book.status) {
                Book.STATUS_READING -> {
                    val total = book.pageCount ?: 0
                    if (total > 0) {
                        val percent = ((book.currentPage.coerceAtLeast(0) * 100) / total)
                            .coerceIn(0, 100)
                        binding.progressRow.visibility = View.VISIBLE
                        binding.progressBar.max = 100
                        binding.progressBar.setProgressCompat(percent, /* animated = */ false)
                        binding.textProgressPercent.text =
                            ctx.getString(R.string.percent_format, percent)
                        binding.textProgressDetail.visibility = View.VISIBLE
                        binding.textProgressDetail.text =
                            ctx.getString(R.string.pages_compact_format, book.currentPage, total)
                    } else {
                        binding.progressRow.visibility = View.GONE
                        binding.textProgressDetail.visibility = View.GONE
                    }
                }
                Book.STATUS_FINISHED -> {
                    binding.progressRow.visibility = View.GONE
                    val finishedAt = book.finishedAt
                    if (finishedAt != null) {
                        binding.textProgressDetail.visibility = View.VISIBLE
                        binding.textProgressDetail.text =
                            ctx.getString(R.string.finished_date_format, formatDate(finishedAt))
                    } else {
                        binding.textProgressDetail.visibility = View.GONE
                    }
                }
                else -> {
                    // WISHLIST — chip alone is enough
                    binding.progressRow.visibility = View.GONE
                    binding.textProgressDetail.visibility = View.GONE
                }
            }
        }
    }

    companion object {
        private val DATE_FMT: DateTimeFormatter =
            DateTimeFormatter.ofPattern("yyyy.MM.dd")

        private fun formatDate(epochMillis: Long): String =
            DATE_FMT.format(Instant.ofEpochMilli(epochMillis).atZone(ZoneId.systemDefault()))

        private val DIFF = object : DiffUtil.ItemCallback<Book>() {
            override fun areItemsTheSame(o: Book, n: Book) = o.id == n.id
            override fun areContentsTheSame(o: Book, n: Book) = o == n
        }
    }
}
