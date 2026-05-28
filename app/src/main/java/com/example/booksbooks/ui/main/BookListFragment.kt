package com.example.booksbooks.ui.main

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.booksbooks.BookDetailActivity
import com.example.booksbooks.data.local.Book
import com.example.booksbooks.databinding.FragmentBookListBinding
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class BookListFragment : Fragment() {

    private var _binding: FragmentBookListBinding? = null
    private val binding get() = _binding!!

    private val vm: MainViewModel by activityViewModels()
    private lateinit var adapter: BookAdapter

    private val status: String by lazy {
        requireArguments().getString(ARG_STATUS) ?: Book.STATUS_READING
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentBookListBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        adapter = BookAdapter { book ->
            val intent = Intent(requireContext(), BookDetailActivity::class.java)
                .putExtra(BookDetailActivity.EXTRA_BOOK_ID, book.id)
            startActivity(intent)
        }
        binding.recyclerBooks.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerBooks.adapter = adapter

        val flow: StateFlow<List<Book>> = when (status) {
            Book.STATUS_READING -> vm.reading
            Book.STATUS_FINISHED -> vm.finished
            else -> vm.wishlist
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                flow.collect { books ->
                    adapter.submitList(books)
                    binding.emptyContainer.visibility =
                        if (books.isEmpty()) View.VISIBLE else View.GONE
                }
            }
        }
    }

    override fun onDestroyView() {
        binding.recyclerBooks.adapter = null
        _binding = null
        super.onDestroyView()
    }

    companion object {
        private const val ARG_STATUS = "status"
        fun newInstance(status: String): BookListFragment = BookListFragment().apply {
            arguments = Bundle().apply { putString(ARG_STATUS, status) }
        }
    }
}
