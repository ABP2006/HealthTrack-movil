package com.example.healthtrack.ui.detail

import android.graphics.Typeface
import android.os.Bundle
import android.util.TypedValue
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.example.healthtrack.R
import com.example.healthtrack.data.preferences.AppPreferences
import com.example.healthtrack.data.repository.HealthRepository
import com.example.healthtrack.databinding.ActivityHistorialBinding
import java.text.SimpleDateFormat
import java.util.Locale

class HistorialActivity : AppCompatActivity() {

    private lateinit var binding: ActivityHistorialBinding
    private val repo = HealthRepository()

    override fun onCreate(savedInstanceState: Bundle?) {
        AppPreferences.apply(this)
        super.onCreate(savedInstanceState)
        binding = ActivityHistorialBinding.inflate(layoutInflater)
        setContentView(binding.root)
    }

    override fun onResume() {
        super.onResume()
        loadHistory()
    }

    private fun loadHistory() {
        repo.loadLatestMetrics({ metrics ->
            binding.listHistorial.removeAllViews()
            if (metrics.isEmpty()) {
                addTextCard("Sin registros", "Cuando guardes metricas apareceran aqui.", "")
                return@loadLatestMetrics
            }
            metrics.forEach { metric ->
                val title = when {
                    metric.presionSistolica != null -> "Presion arterial"
                    metric.glucosa != null -> "Glucosa"
                    metric.frecuenciaCardiaca != null -> "Frecuencia cardiaca"
                    metric.peso != null -> "Peso corporal"
                    else -> "Metrica"
                }
                val value = when {
                    metric.presionSistolica != null -> "${metric.presionSistolica}/${metric.presionDiastolica} mmHg"
                    metric.glucosa != null -> "${metric.glucosa} mg/dL"
                    metric.frecuenciaCardiaca != null -> "${metric.frecuenciaCardiaca} bpm"
                    metric.peso != null -> "${metric.peso} kg"
                    else -> "-"
                }
                val date = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(metric.fecha.toDate())
                addTextCard(title, date, "$value · ${metric.nivelAlerta}")
            }
        }, {
            Toast.makeText(this, "No se pudo cargar el historial", Toast.LENGTH_SHORT).show()
        })
    }

    private fun addTextCard(title: String, subtitle: String, value: String) {
        val card = LinearLayout(this)
        card.orientation = LinearLayout.VERTICAL
        card.setPadding(18.dp(), 14.dp(), 18.dp(), 14.dp())
        card.background = ContextCompat.getDrawable(this, R.drawable.bg_card)

        val params = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
        params.setMargins(0, 0, 0, 10.dp())
        card.layoutParams = params

        card.addView(TextView(this).apply {
            text = title
            textSize = 15f
            setTextColor(resolveColor(android.R.attr.textColorPrimary))
            setTypeface(typeface, Typeface.BOLD)
        })
        card.addView(TextView(this).apply {
            text = subtitle
            textSize = 12f
            setTextColor(resolveColor(android.R.attr.textColorSecondary))
        })
        if (value.isNotBlank()) {
            card.addView(TextView(this).apply {
                text = value
                textSize = 16f
                setTextColor(ContextCompat.getColor(this@HistorialActivity, R.color.light_primary))
            })
        }
        binding.listHistorial.addView(card)
    }

    private fun Int.dp(): Int = (this * resources.displayMetrics.density).toInt()

    private fun resolveColor(attr: Int): Int {
        val typedValue = TypedValue()
        theme.resolveAttribute(attr, typedValue, true)
        return typedValue.data
    }
}