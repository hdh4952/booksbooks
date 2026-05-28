package com.example.booksbooks.ui.main

import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentActivity
import androidx.viewpager2.adapter.FragmentStateAdapter
import com.example.booksbooks.data.local.Book

class BookPagerAdapter(activity: FragmentActivity) : FragmentStateAdapter(activity) {
    override fun getItemCount(): Int = 3
    override fun createFragment(position: Int): Fragment {
        val status = when (position) {
            0 -> Book.STATUS_READING
            1 -> Book.STATUS_FINISHED
            else -> Book.STATUS_WISHLIST
        }
        return BookListFragment.newInstance(status)
    }
}
