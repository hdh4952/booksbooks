package com.example.booksbooks.ui.main

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.booksbooks.R
import com.example.booksbooks.data.local.Book
import com.example.booksbooks.databinding.ItemBookBinding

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
            binding.textTitle.text = book.title
            binding.textAuthor.text = book.author.ifBlank { "—" }
            binding.ratingBar.rating = book.rating
            val total = book.pageCount ?: 0
            binding.textProgress.text = if (total > 0) {
                binding.root.context.getString(
                    R.string.progress_format, book.currentPage, total
                )
            } else {
                ""
            }
            Glide.with(binding.imageCover)
                .load(book.coverUrl)
                .placeholder(R.drawable.ic_book_placeholder)
                .error(R.drawable.ic_book_placeholder)
                .into(binding.imageCover)

            binding.root.setOnClickListener { onClick(book) }
        }
    }

    companion object {
        private val DIFF = object : DiffUtil.ItemCallback<Book>() {
            override fun areItemsTheSame(o: Book, n: Book) = o.id == n.id
            override fun areContentsTheSame(o: Book, n: Book) = o == n
        }
    }
}
