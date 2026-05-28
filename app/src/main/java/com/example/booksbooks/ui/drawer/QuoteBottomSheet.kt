package com.example.booksbooks.ui.drawer

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.lifecycle.lifecycleScope
import com.example.booksbooks.R
import com.example.booksbooks.data.repository.BookRepository
import com.example.booksbooks.databinding.FragmentQuoteBinding
import com.example.booksbooks.util.Result
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import kotlinx.coroutines.launch

class QuoteBottomSheet : BottomSheetDialogFragment() {

    private var _binding: FragmentQuoteBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentQuoteBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        binding.btnRetry.setOnClickListener { fetch() }
        fetch()
    }

    private fun fetch() {
        binding.progressLoading.visibility = View.VISIBLE
        binding.btnRetry.visibility = View.GONE
        binding.textQuote.text = getString(R.string.quote_loading)
        binding.textAuthor.text = ""
        lifecycleScope.launch {
            when (val r = BookRepository.get(requireContext()).fetchTodayQuote()) {
                is Result.Success -> {
                    binding.progressLoading.visibility = View.GONE
                    val q = r.data
                    binding.textQuote.text = q.quote?.let { "“$it”" } ?: ""
                    binding.textAuthor.text = q.author?.let { "— $it" } ?: ""
                }
                is Result.Error -> {
                    binding.progressLoading.visibility = View.GONE
                    binding.textQuote.text = r.message
                    binding.textAuthor.text = ""
                    binding.btnRetry.visibility = View.VISIBLE
                }
                else -> Unit
            }
        }
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }
}
