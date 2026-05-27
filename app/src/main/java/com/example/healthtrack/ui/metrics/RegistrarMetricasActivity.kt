package com.example.healthtrack.ui.metrics

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.example.healthtrack.data.preferences.AppPreferences
import com.example.healthtrack.databinding.ActivityRegistrarMetricaBinding

class RegistrarMetricasActivity : AppCompatActivity() {

    private lateinit var binding: ActivityRegistrarMetricaBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        AppPreferences.apply(this)
        super.onCreate(savedInstanceState)
        binding = ActivityRegistrarMetricaBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnBack.setOnClickListener { finish() }

        binding.cardPresion.setOnClickListener {
            startActivity(Intent(this, FormPresionActivity::class.java))
        }
        binding.cardGlucosa.setOnClickListener {
            startActivity(Intent(this, FormGlucosaActivity::class.java))
        }
        binding.cardFrecuencia.setOnClickListener {
            startActivity(Intent(this, FormFrecuenciaActivity::class.java))
        }
        binding.cardPeso.setOnClickListener {
            startActivity(Intent(this, FormPesoActivity::class.java))
        }
    }
}