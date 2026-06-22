package com.example.booksbooks

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.HapticFeedbackConstants
import android.view.View
import android.view.inputmethod.EditorInfo
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.bumptech.glide.Glide
import com.example.booksbooks.data.local.Book
import com.example.booksbooks.databinding.ActivityAddBookBinding
import com.example.booksbooks.ui.add.AddBookViewModel
import com.example.booksbooks.ui.add.BarcodeImageScanner
import com.example.booksbooks.ui.add.SearchUiState
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch

class AddBookActivity : AppCompatActivity() {

    companion object {
        const val RESULT_BOOK_ID = "added_book_id"
    }

    private lateinit var binding: ActivityAddBookBinding
    private val vm: AddBookViewModel by viewModels()

    private val pickImageLauncher = registerForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) onImagePicked(uri)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAddBookBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)
        binding.toolbar.setNavigationOnClickListener { finish() }

        binding.cardPickImage.setOnClickListener { launchImagePicker() }

        binding.btnManualSearch.setOnClickListener {
            val q = binding.editManualSearch.text?.toString().orEmpty().trim()
            if (q.isNotEmpty()) vm.searchByQuery(q)
        }
        binding.editManualSearch.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                val q = binding.editManualSearch.text?.toString().orEmpty().trim()
                if (q.isNotEmpty()) vm.searchByQuery(q)
                true
            } else false
        }

        binding.toggleStatus.check(R.id.btnStatusReading)
        binding.toggleStatus.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (!isChecked) return@addOnButtonCheckedListener
            val status = when (checkedId) {
                R.id.btnStatusFinished -> Book.STATUS_FINISHED
                R.id.btnStatusWishlist -> Book.STATUS_WISHLIST
                else -> Book.STATUS_READING
            }
            vm.setStatus(status)
        }

        binding.btnAddToShelf.setOnClickListener {
            lifecycleScope.launch {
                val id = vm.saveBook()
                if (id > 0) {
                    val data = Intent().putExtra(RESULT_BOOK_ID, id)
                    setResult(RESULT_OK, data)
                    finish()
                } else {
                    Snackbar.make(binding.addRoot, R.string.book_not_found, Snackbar.LENGTH_SHORT).show()
                }
            }
        }

        observeState()
    }

    private fun observeState() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                vm.state.collect { render(it) }
            }
        }
    }

    private fun render(state: SearchUiState) {
        when (state) {
            SearchUiState.Idle -> {
                binding.progressLoading.visibility = View.GONE
                binding.cardResult.visibility = View.GONE
            }
            SearchUiState.Loading -> {
                binding.progressLoading.visibility = View.VISIBLE
                binding.cardResult.visibility = View.GONE
            }
            is SearchUiState.Loaded -> {
                binding.progressLoading.visibility = View.GONE
                binding.cardResult.visibility = View.VISIBLE
                val info = state.info
                binding.textResultTitle.text = info.title ?: "(제목 없음)"
                binding.textResultAuthor.text = info.authors?.joinToString(", ") ?: ""
                binding.textResultPublisher.text = info.publisher ?: ""
                binding.textResultDescription.text = info.description ?: ""
                Glide.with(this)
                    .load(info.imageLinks?.thumbnail?.replace("http://", "https://"))
                    .placeholder(R.drawable.ic_book_placeholder)
                    .error(R.drawable.ic_book_placeholder)
                    .into(binding.imageResultCover)
            }
            is SearchUiState.Error -> {
                binding.progressLoading.visibility = View.GONE
                binding.cardResult.visibility = View.GONE
                Snackbar.make(binding.addRoot, state.message, Snackbar.LENGTH_LONG).show()
            }
        }
    }

    private fun launchImagePicker() {
        pickImageLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }

    private fun onImagePicked(uri: Uri) {
        binding.imagePicked.visibility = View.VISIBLE
        binding.pickPlaceholder.visibility = View.GONE
        Glide.with(this).load(uri).into(binding.imagePicked)

        BarcodeImageScanner.scan(
            context = this,
            uri = uri,
            onResult = { isbn ->
                if (!isbn.isNullOrBlank()) {
                    binding.cardPickImage.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                    binding.editManualSearch.setText(isbn)
                    vm.searchByIsbn(isbn)
                } else {
                    Snackbar.make(
                        binding.addRoot,
                        R.string.barcode_not_found,
                        Snackbar.LENGTH_LONG
                    ).show()
                }
            },
            onError = {
                Snackbar.make(
                    binding.addRoot,
                    R.string.barcode_scan_failed,
                    Snackbar.LENGTH_LONG
                ).show()
            }
        )
    }
}
