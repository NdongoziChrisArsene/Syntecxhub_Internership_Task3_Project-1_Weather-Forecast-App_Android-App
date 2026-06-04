package com.chrisarsene.weatherapp

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView
import androidx.core.view.isVisible
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import com.bumptech.glide.Glide
import com.google.android.material.progressindicator.CircularProgressIndicator
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader

class MainActivity : AppCompatActivity() {

    private lateinit var viewModel: WeatherViewModel

    private lateinit var etCity: EditText
    private lateinit var btnSearch: ImageButton
    private lateinit var btnExport: ImageButton
    private lateinit var btnImport: ImageButton
    private lateinit var progressBar: CircularProgressIndicator
    private lateinit var errorCard: CardView
    private lateinit var tvError: TextView
    private lateinit var weatherCard: CardView

    private lateinit var ivIcon: ImageView
    private lateinit var tvCity: TextView
    private lateinit var tvTemp: TextView
    private lateinit var tvFeelsLike: TextView
    private lateinit var tvDesc: TextView
    private lateinit var tvHumidity: TextView
    private lateinit var tvWind: TextView
    private lateinit var tvVisibility: TextView
    private lateinit var tvPressure: TextView
    private lateinit var tvSunrise: TextView
    private lateinit var tvSunset: TextView

    private var lastData: WeatherDisplay? = null

    private val exportLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri -> uri?.let { exportWeather(it) } }

    private val importLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> uri?.let { importWeather(it) } }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        bindViews()
        setupViewModel()
        setupSearch()
        setupExportImport()

        val last = viewModel.loadLastCity()
        if (last != null) {
            etCity.setText(last)
            viewModel.search(last)
        }
    }

    private fun bindViews() {
        etCity = findViewById(R.id.etCity)
        btnSearch = findViewById(R.id.btnSearch)
        btnExport = findViewById(R.id.btnExport)
        btnImport = findViewById(R.id.btnImport)
        progressBar = findViewById(R.id.progressBar)
        errorCard = findViewById(R.id.errorCard)
        tvError = findViewById(R.id.tvError)
        weatherCard = findViewById(R.id.weatherCard)
        ivIcon = findViewById(R.id.ivIcon)
        tvCity = findViewById(R.id.tvCity)
        tvTemp = findViewById(R.id.tvTemp)
        tvFeelsLike = findViewById(R.id.tvFeelsLike)
        tvDesc = findViewById(R.id.tvDesc)
        tvHumidity = findViewById(R.id.tvHumidity)
        tvWind = findViewById(R.id.tvWind)
        tvVisibility = findViewById(R.id.tvVisibility)
        tvPressure = findViewById(R.id.tvPressure)
        tvSunrise = findViewById(R.id.tvSunrise)
        tvSunset = findViewById(R.id.tvSunset)
    }

    private fun setupViewModel() {
        val repo = WeatherRepository(this)
        val factory = WeatherViewModelFactory(repo)
        viewModel = ViewModelProvider(this, factory)[WeatherViewModel::class.java]

        lifecycleScope.launch {
            viewModel.state.collectLatest { state ->
                progressBar.isVisible = state is UiState.Loading
                errorCard.isVisible = state is UiState.Error
                weatherCard.isVisible = state is UiState.Success

                when (state) {
                    is UiState.Success -> renderWeather(state.data)
                    is UiState.Error -> tvError.text = state.message
                    else -> Unit
                }
            }
        }
    }

    private fun setupSearch() {
        btnSearch.setOnClickListener { doSearch() }

        etCity.setOnEditorActionListener { _, actionId, event ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH ||
                event?.keyCode == KeyEvent.KEYCODE_ENTER) {
                doSearch()
                true
            } else false
        }
    }

    private fun setupExportImport() {
        btnExport.setOnClickListener {
            if (lastData == null) {
                Toast.makeText(this, "No weather data to export", Toast.LENGTH_SHORT).show()
            } else {
                exportLauncher.launch("weather_${lastData!!.city}.json")
            }
        }
        btnImport.setOnClickListener { importLauncher.launch(arrayOf("application/json")) }
    }

    private fun doSearch() {
        val city = etCity.text.toString().trim()
        if (city.isBlank()) {
            etCity.error = "Enter a city name"
            return
        }
        hideKeyboard()
        viewModel.search(city)
    }

    private fun renderWeather(data: WeatherDisplay) {
        lastData = data
        tvCity.text = "${data.city}, ${data.country}"
        tvTemp.text = data.temperature
        tvFeelsLike.text = data.feelsLike
        tvDesc.text = data.description
        tvHumidity.text = data.humidity
        tvWind.text = data.windSpeed
        tvVisibility.text = data.visibility
        tvPressure.text = data.pressure
        tvSunrise.text = data.sunrise
        tvSunset.text = data.sunset

        Glide.with(this)
            .load(data.iconUrl)
            .into(ivIcon)
    }

    private fun exportWeather(uri: Uri) {
        val data = lastData ?: return
        try {
            val obj = JSONObject().apply {
                put("city", data.city)
                put("country", data.country)
                put("temperature", data.temperature)
                put("feelsLike", data.feelsLike)
                put("description", data.description)
                put("humidity", data.humidity)
                put("windSpeed", data.windSpeed)
                put("visibility", data.visibility)
                put("pressure", data.pressure)
                put("sunrise", data.sunrise)
                put("sunset", data.sunset)
                put("iconUrl", data.iconUrl)
            }
            contentResolver.openOutputStream(uri)?.use {
                it.write(obj.toString(2).toByteArray())
            }
            Toast.makeText(this, "Exported successfully", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            Toast.makeText(this, "Export failed", Toast.LENGTH_SHORT).show()
        }
    }

    private fun importWeather(uri: Uri) {
        try {
            val text = contentResolver.openInputStream(uri)?.use {
                BufferedReader(InputStreamReader(it)).readText()
            } ?: return

            val obj = JSONObject(text)
            val data = WeatherDisplay(
                city = obj.getString("city"),
                country = obj.getString("country"),
                temperature = obj.getString("temperature"),
                feelsLike = obj.getString("feelsLike"),
                description = obj.getString("description"),
                humidity = obj.getString("humidity"),
                windSpeed = obj.getString("windSpeed"),
                visibility = obj.getString("visibility"),
                pressure = obj.getString("pressure"),
                sunrise = obj.getString("sunrise"),
                sunset = obj.getString("sunset"),
                iconUrl = obj.getString("iconUrl")
            )
            renderWeather(data)
            weatherCard.isVisible = true
            errorCard.isVisible = false
            Toast.makeText(this, "Imported: ${data.city}", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            Toast.makeText(this, "Import failed: invalid file", Toast.LENGTH_SHORT).show()
        }
    }

    private fun hideKeyboard() {
        val imm = getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager
        imm.hideSoftInputFromWindow(etCity.windowToken, 0)
    }
}
