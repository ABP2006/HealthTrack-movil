package com.example.healthtrack.ui.metrics

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.healthtrack.data.preferences.AppPreferences
import com.example.healthtrack.data.repository.HealthMetric
import com.example.healthtrack.data.repository.HealthRepository
import com.example.healthtrack.databinding.ActivityFormFrecuenciaBinding

class FormFrecuenciaActivity : AppCompatActivity() {
    private lateinit var binding: ActivityFormFrecuenciaBinding
    private val repo = HealthRepository()

    override fun onCreate(savedInstanceState: Bundle?) {
        AppPreferences.apply(this)
        super.onCreate(savedInstanceState)
        binding = ActivityFormFrecuenciaBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.btnBack.setOnClickListener { finish() }
        binding.btnGuardar.setOnClickListener {
            val valor = binding.etFrecuencia.text.toString()
            if (valor.isEmpty()) {
                Toast.makeText(this, "Por favor ingresa un valor", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            repo.saveMetric(
                HealthMetric(frecuenciaCardiaca = valor.toIntOrNull()),
                {
                    Toast.makeText(this, "Frecuencia $valor bpm guardada", Toast.LENGTH_SHORT).show()
                    finish()
                },
                { Toast.makeText(this, "No se pudo guardar en Firebase", Toast.LENGTH_SHORT).show() }
            )
        }
    }
}