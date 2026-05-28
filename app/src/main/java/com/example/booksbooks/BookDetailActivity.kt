package com.example.booksbooks

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.bumptech.glide.Glide
import com.example.booksbooks.data.local.Book
import com.example.booksbooks.databinding.ActivityBookDetailBinding
import com.example.booksbooks.ui.detail.BookDetailViewModel
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch

class BookDetailActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_BOOK_ID = "book_id"
    }

    private lateinit var binding: ActivityBookDetailBinding
    private val vm: BookDetailViewModel by viewModels()
    private var current: Book? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityBookDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.toolbar.setNavigationOnClickListener { finish() }
        binding.toolbar.setOnMenuItemClickListener { item ->
            when (item.itemId) {
                R.id.action_share -> { shareBook(); true }
                R.id.action_delete -> { confirmDelete(); true }
                else -> false
            }
        }

        binding.btnSave.setOnClickListener { saveEdits() }

        binding.sliderProgress.addOnChangeListener { _, value, _ ->
            updateProgressLabel(value.toInt(), current?.pageCount)
        }

        val id = intent.getLongExtra(EXTRA_BOOK_ID, -1L)
        if (id <= 0) {
            Snackbar.make(binding.detailRoot, "잘못된 책 ID 입니다", Snackbar.LENGTH_SHORT).show()
            finish()
            return
        }

        observe()
        vm.load(id)
    }

    private fun observe() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                vm.book.collect { book ->
                    if (book == null) {
                        binding.progressLoading.visibility = View.VISIBLE
                        binding.contentContainer.visibility = View.GONE
                    } else {
                        binding.progressLoading.visibility = View.GONE
                        binding.contentContainer.visibility = View.VISIBLE
                        bind(book)
                    }
                }
            }
        }
    }

    private fun bind(book: Book) {
        current = book
        binding.textTitle.text = book.title
        binding.textAuthor.text = book.author.ifBlank { "—" }
        binding.textPublisher.text = listOfNotNull(
            book.publisher?.takeIf { it.isNotBlank() },
            book.pageCount?.takeIf { it > 0 }?.let { "${it}p" }
        ).joinToString(" · ")
        binding.ratingBar.rating = book.rating

        val checkedId = when (book.status) {
            Book.STATUS_FINISHED -> R.id.btnStatusFinished
            Book.STATUS_WISHLIST -> R.id.btnStatusWishlist
            else -> R.id.btnStatusReading
        }
        binding.toggleStatus.check(checkedId)

        bindProgress(book)
        binding.editMemo.setText(book.memo)

        Glide.with(this)
            .load(book.coverUrl)
            .placeholder(R.drawable.ic_book_placeholder)
            .error(R.drawable.ic_book_placeholder)
            .into(binding.imageCover)
    }

    private fun bindProgress(book: Book) {
        val total = (book.pageCount ?: 0).coerceAtLeast(0)
        val slider = binding.sliderProgress
        if (total > 0) {
            slider.isEnabled = true
            slider.valueFrom = 0f
            slider.valueTo = total.toFloat()
            slider.value = book.currentPage.toFloat().coerceIn(0f, total.toFloat())
        } else {
            slider.isEnabled = false
            slider.valueFrom = 0f
            slider.valueTo = 1f
            slider.value = 0f
        }
        updateProgressLabel(slider.value.toInt(), book.pageCount)
    }

    private fun updateProgressLabel(current: Int, total: Int?) {
        binding.textProgressLabel.text = if (total != null && total > 0) {
            val pct = (current * 100 / total).coerceIn(0, 100)
            getString(R.string.detail_progress_label, current, total, pct)
        } else {
            getString(R.string.detail_progress_unknown)
        }
    }

    private fun saveEdits() {
        val book = current ?: return
        val newStatus = when (binding.toggleStatus.checkedButtonId) {
            R.id.btnStatusFinished -> Book.STATUS_FINISHED
            R.id.btnStatusWishlist -> Book.STATUS_WISHLIST
            else -> Book.STATUS_READING
        }
        val currentPage = binding.sliderProgress.value.toInt()
        val now = System.currentTimeMillis()
        val updated = book.copy(
            status = newStatus,
            rating = binding.ratingBar.rating,
            currentPage = currentPage,
            memo = binding.editMemo.text?.toString().orEmpty(),
            startedAt = if (newStatus == Book.STATUS_READING && book.startedAt == null) now else book.startedAt,
            finishedAt = if (newStatus == Book.STATUS_FINISHED) (book.finishedAt ?: now) else book.finishedAt
        )
        vm.save(updated)
        current = updated
        Snackbar.make(binding.detailRoot, R.string.saved, Snackbar.LENGTH_SHORT).show()
    }

    private fun shareBook() {
        val b = current ?: return
        val text = buildString {
            append("📚 ${b.title}\n")
            if (b.author.isNotBlank()) append("저자: ${b.author}\n")
            if (!b.publisher.isNullOrBlank()) append("출판사: ${b.publisher}\n")
            if (b.rating > 0f) append("내 별점: ${b.rating}/5\n")
            if (b.memo.isNotBlank()) append("\n내 메모:\n${b.memo}")
        }
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, getString(R.string.share_subject))
            putExtra(Intent.EXTRA_TEXT, text)
        }
        startActivity(Intent.createChooser(send, getString(R.string.share_chooser)))
    }

    private fun confirmDelete() {
        AlertDialog.Builder(this)
            .setTitle(R.string.confirm_delete_title)
            .setMessage(R.string.confirm_delete_message)
            .setNegativeButton(android.R.string.cancel, null)
            .setPositiveButton(R.string.action_delete) { _, _ ->
                lifecycleScope.launch {
                    vm.delete()
                    Snackbar.make(binding.detailRoot, R.string.deleted, Snackbar.LENGTH_SHORT).show()
                    finish()
                }
            }
            .show()
    }
}
