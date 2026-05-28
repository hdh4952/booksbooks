package com.example.booksbooks

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.GravityCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.booksbooks.databinding.ActivityMainBinding
import com.example.booksbooks.ui.drawer.QuoteBottomSheet
import com.example.booksbooks.ui.drawer.WeatherBottomSheet
import com.example.booksbooks.ui.main.BookPagerAdapter
import com.example.booksbooks.ui.main.MainViewModel
import com.google.android.material.snackbar.Snackbar
import com.google.android.material.tabs.TabLayoutMediator
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private val vm: MainViewModel by viewModels()

    private val addBookLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val addedId = result.data?.getLongExtra(AddBookActivity.RESULT_BOOK_ID, -1L) ?: -1L
            if (addedId > 0) {
                Snackbar.make(binding.drawerLayout, R.string.added_to_shelf, Snackbar.LENGTH_SHORT).show()
                vm.refreshStats()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)
        binding.toolbar.setNavigationOnClickListener {
            binding.drawerLayout.openDrawer(GravityCompat.START)
        }

        binding.viewPager.adapter = BookPagerAdapter(this)
        TabLayoutMediator(binding.tabLayout, binding.viewPager) { tab, position ->
            tab.text = when (position) {
                0 -> getString(R.string.tab_reading)
                1 -> getString(R.string.tab_finished)
                else -> getString(R.string.tab_wishlist)
            }
        }.attach()

        binding.fabAdd.setOnClickListener {
            addBookLauncher.launch(Intent(this, AddBookActivity::class.java))
        }

        binding.navView.setNavigationItemSelectedListener { item ->
            binding.drawerLayout.closeDrawer(GravityCompat.START)
            when (item.itemId) {
                R.id.nav_stats -> { showStats(); true }
                R.id.nav_quote -> {
                    QuoteBottomSheet().show(supportFragmentManager, "quote")
                    true
                }
                R.id.nav_weather -> {
                    WeatherBottomSheet().show(supportFragmentManager, "weather")
                    true
                }
                else -> false
            }
        }

        vm.refreshStats()
        observeStats()

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (binding.drawerLayout.isDrawerOpen(GravityCompat.START)) {
                    binding.drawerLayout.closeDrawer(GravityCompat.START)
                } else {
                    isEnabled = false
                    onBackPressedDispatcher.onBackPressed()
                }
            }
        })
    }

    private fun observeStats() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                vm.stats.collect { /* could update header summary */ }
            }
        }
    }

    private fun showStats() {
        vm.refreshStats()
        val s = vm.stats.value
        AlertDialog.Builder(this)
            .setTitle(R.string.menu_stats)
            .setMessage(getString(R.string.stats_format, s.reading, s.finished, s.wishlist))
            .setPositiveButton(R.string.action_close, null)
            .show()
    }

}
