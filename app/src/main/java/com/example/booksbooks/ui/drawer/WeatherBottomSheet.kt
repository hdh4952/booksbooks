package com.example.booksbooks.ui.drawer

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.lifecycle.lifecycleScope
import com.example.booksbooks.R
import com.example.booksbooks.data.remote.dto.WeatherResponse
import com.example.booksbooks.data.repository.BookRepository
import com.example.booksbooks.databinding.FragmentWeatherBinding
import com.example.booksbooks.util.Result
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import kotlinx.coroutines.launch

class WeatherBottomSheet : BottomSheetDialogFragment() {

    private var _binding: FragmentWeatherBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentWeatherBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        binding.btnRetry.setOnClickListener { fetch() }
        fetch()
    }

    private fun fetch() {
        binding.progressLoading.visibility = View.VISIBLE
        binding.btnRetry.visibility = View.GONE
        binding.textCondition.text = ""
        binding.textTemperature.text = getString(R.string.weather_loading)
        binding.textRecommendation.text = ""

        lifecycleScope.launch {
            when (val r = BookRepository.get(requireContext()).fetchWeather()) {
                is Result.Success -> {
                    binding.progressLoading.visibility = View.GONE
                    render(r.data)
                }
                is Result.Error -> {
                    binding.progressLoading.visibility = View.GONE
                    binding.textCondition.text = ""
                    binding.textTemperature.text = r.message
                    binding.textRecommendation.text = getString(R.string.weather_recommend_default)
                    binding.btnRetry.visibility = View.VISIBLE
                }
                else -> Unit
            }
        }
    }

    private fun render(resp: WeatherResponse) {
        val info = resp.weather?.firstOrNull()
        val condition = info?.description ?: info?.main ?: "—"
        val cityName = resp.name ?: "Busan"
        val temp = resp.main?.temp ?: 0.0
        binding.textCondition.text = "$cityName · $condition"
        binding.textTemperature.text = getString(R.string.weather_temp_format, condition, temp)
        binding.textRecommendation.text = recommendation(info?.main)
    }

    private fun recommendation(mainKey: String?): String = when (mainKey?.lowercase()) {
        "rain", "drizzle", "thunderstorm" -> getString(R.string.weather_recommend_rain)
        "snow" -> getString(R.string.weather_recommend_snow)
        "clear" -> getString(R.string.weather_recommend_clear)
        "clouds", "mist", "fog", "haze" -> getString(R.string.weather_recommend_clouds)
        else -> getString(R.string.weather_recommend_default)
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }
}
