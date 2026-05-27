package com.example.healthtrack.ui.metrics

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.healthtrack.data.preferences.AppPreferences
import com.example.healthtrack.data.repository.HealthMetric
import com.example.healthtrack.data.repository.HealthRepository
import com.example.healthtrack.databinding.ActivityFormPresionBinding

class FormPresionActivity : AppCompatActivity() {
    private lateinit var binding: ActivityFormPresionBinding
    private val repo = HealthRepository()

    override fun onCreate(savedInstanceState: Bundle?) {
        AppPreferences.apply(this)
        super.onCreate(savedInstanceState)
        binding = ActivityFormPresionBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.btnBack.setOnClickListener { finish() }
        binding.btnGuardar.setOnClickListener {
            val sis = binding.etSistolica.text.toString()
            val dia = binding.etDiastolica.text.toString()
            if (sis.isEmpty() || dia.isEmpty()) {
                Toast.makeText(this, "Por favor llena los dos campos", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            repo.saveMetric(
                HealthMetric(
                    presionSistolica = sis.toIntOrNull(),
                    presionDiastolica = dia.toIntOrNull()
                ),
                {
                    Toast.makeText(this, "Presion $sis/$dia mmHg guardada", Toast.LENGTH_SHORT).show()
                    finish()
                },
                { Toast.makeText(this, "No se pudo guardar en Firebase", Toast.LENGTH_SHORT).show() }
            )
        }
    }
}