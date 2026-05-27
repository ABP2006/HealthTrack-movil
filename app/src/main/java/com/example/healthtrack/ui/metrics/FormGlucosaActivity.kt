package com.example.healthtrack.ui.metrics

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.healthtrack.data.preferences.AppPreferences
import com.example.healthtrack.data.repository.HealthMetric
import com.example.healthtrack.data.repository.HealthRepository
import com.example.healthtrack.databinding.ActivityFormGlucosaBinding

class FormGlucosaActivity : AppCompatActivity() {
    private lateinit var binding: ActivityFormGlucosaBinding
    private val repo = HealthRepository()

    override fun onCreate(savedInstanceState: Bundle?) {
        AppPreferences.apply(this)
        super.onCreate(savedInstanceState)
        binding = ActivityFormGlucosaBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.btnBack.setOnClickListener { finish() }
        binding.btnGuardar.setOnClickListener {
            val valor = binding.etGlucosa.text.toString()
            if (valor.isEmpty()) {
                Toast.makeText(this, "Por favor ingresa un valor", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            repo.saveMetric(
                HealthMetric(glucosa = valor.toIntOrNull()),
                {
                    Toast.makeText(this, "Glucosa $valor mg/dL guardada", Toast.LENGTH_SHORT).show()
                    finish()
                },
                { Toast.makeText(this, "No se pudo guardar en Firebase", Toast.LENGTH_SHORT).show() }
            )
        }
    }
}