package com.example.booksbooks

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.HapticFeedbackConstants
import android.view.View
import android.view.inputmethod.EditorInfo
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.bumptech.glide.Glide
import com.example.booksbooks.data.local.Book
import com.example.booksbooks.databinding.ActivityAddBookBinding
import com.example.booksbooks.ui.add.AddBookViewModel
import com.example.booksbooks.ui.add.BarcodeAnalyzer
import com.example.booksbooks.ui.add.SearchUiState
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch
import java.util.concurrent.Executors

class AddBookActivity : AppCompatActivity() {

    companion object {
        const val RESULT_BOOK_ID = "added_book_id"
    }

    private lateinit var binding: ActivityAddBookBinding
    private val vm: AddBookViewModel by viewModels()

    private val cameraExecutor = Executors.newSingleThreadExecutor()
    private var analyzer: BarcodeAnalyzer? = null
    private val mainHandler = Handler(Looper.getMainLooper())
    private val scanTimeoutRunnable = Runnable {
        if (vm.state.value == SearchUiState.Idle) {
            Snackbar.make(binding.addRoot, R.string.scan_timeout_hint, Snackbar.LENGTH_LONG).show()
        }
    }

    private val cameraPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) startCamera()
        else fallbackToManual(getString(R.string.camera_permission_needed))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAddBookBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)
        binding.toolbar.setNavigationOnClickListener { finish() }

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
        requestCameraOrFallback()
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
                analyzer?.stop()
            }
            is SearchUiState.Error -> {
                binding.progressLoading.visibility = View.GONE
                binding.cardResult.visibility = View.GONE
                Snackbar.make(binding.addRoot, state.message, Snackbar.LENGTH_LONG).show()
            }
        }
    }

    private fun requestCameraOrFallback() {
        val granted = ContextCompat.checkSelfPermission(
            this, Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) startCamera()
        else cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
    }

    private fun startCamera() {
        val providerFuture = ProcessCameraProvider.getInstance(this)
        providerFuture.addListener({
            try {
                val provider = providerFuture.get()
                val preview = Preview.Builder().build().also {
                    it.setSurfaceProvider(binding.cameraPreview.surfaceProvider)
                }
                analyzer = BarcodeAnalyzer { isbn -> onIsbnDetected(isbn) }
                val imageAnalysis = ImageAnalysis.Builder()
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build()
                    .also { it.setAnalyzer(cameraExecutor, analyzer!!) }
                provider.unbindAll()
                provider.bindToLifecycle(
                    this, CameraSelector.DEFAULT_BACK_CAMERA, preview, imageAnalysis
                )
                mainHandler.removeCallbacks(scanTimeoutRunnable)
                mainHandler.postDelayed(scanTimeoutRunnable, 12_000L)
            } catch (t: Throwable) {
                fallbackToManual("카메라를 사용할 수 없습니다. 수동 검색을 이용해 주세요")
            }
        }, ContextCompat.getMainExecutor(this))
    }

    private fun onIsbnDetected(isbn: String) {
        runOnUiThread {
            mainHandler.removeCallbacks(scanTimeoutRunnable)
            binding.cameraContainer.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
            binding.editManualSearch.setText(isbn)
            vm.searchByIsbn(isbn)
        }
    }

    private fun fallbackToManual(message: String) {
        binding.cameraContainer.visibility = View.GONE
        Snackbar.make(binding.addRoot, message, Snackbar.LENGTH_LONG).show()
    }

    override fun onDestroy() {
        analyzer?.stop()
        mainHandler.removeCallbacks(scanTimeoutRunnable)
        cameraExecutor.shutdown()
        super.onDestroy()
    }
}
