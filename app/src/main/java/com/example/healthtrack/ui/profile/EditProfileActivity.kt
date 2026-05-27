package com.example.healthtrack.ui.profile

import android.R
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Spinner
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.healthtrack.data.preferences.AppPreferences
import com.example.healthtrack.data.repository.HealthRepository
import com.example.healthtrack.data.repository.UserProfile
import com.example.healthtrack.databinding.ActivityEditProfileBinding
import com.google.firebase.auth.FirebaseAuth

class EditProfileActivity : AppCompatActivity() {
    private lateinit var binding: ActivityEditProfileBinding
    private val repo = HealthRepository()
    private var currentProfile: UserProfile? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        AppPreferences.apply(this)
        super.onCreate(savedInstanceState)
        binding = ActivityEditProfileBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnBack.setOnClickListener { finish() }
        setupSpinners()
        loadProfile()
        binding.btnGuardar.setOnClickListener { saveProfile() }
    }

    private fun setupSpinners() {
        binding.spSexo.adapter = ArrayAdapter(
            this,
            R.layout.simple_spinner_dropdown_item,
            listOf("Femenino", "Masculino", "Otro", "Prefiero no decir")
        )
        binding.spCondicion.adapter = ArrayAdapter(
            this,
            R.layout.simple_spinner_dropdown_item,
            listOf("Hipertension", "Diabetes", "Obesidad", "Cardiopatia", "Otra")
        )
    }

    private fun loadProfile() {
        repo.loadProfile(profileLoaded@{ profile ->
            currentProfile = profile
            if (profile == null) return@profileLoaded
            binding.etNombre.setText(profile.nombre)
            binding.etEdad.setText(profile.edad?.toString().orEmpty())
            binding.etEstatura.setText(profile.estaturaCm?.toString().orEmpty())
            binding.etCiudad.setText(profile.ciudad)
            setSpinner(binding.spSexo, profile.sexo)
            setSpinner(binding.spCondicion, profile.condicion)
        }, { Toast.makeText(this, "No se pudo cargar el perfil", Toast.LENGTH_SHORT).show() })
    }

    private fun saveProfile() {
        val old = currentProfile ?: UserProfile(
            uid = FirebaseAuth.getInstance().currentUser?.uid.orEmpty(),
            correo = FirebaseAuth.getInstance().currentUser?.email.orEmpty()
        )
        val updated = old.copy(
            nombre = binding.etNombre.text.toString().trim(),
            edad = binding.etEdad.text.toString().toIntOrNull(),
            sexo = binding.spSexo.selectedItem.toString(),
            estaturaCm = binding.etEstatura.text.toString().toDoubleOrNull(),
            ciudad = binding.etCiudad.text.toString().trim(),
            condicion = binding.spCondicion.selectedItem.toString()
        )
        repo.saveProfile(updated, {
            Toast.makeText(this, "Perfil actualizado", Toast.LENGTH_SHORT).show()
            finish()
        }, { Toast.makeText(this, "No se pudo guardar", Toast.LENGTH_SHORT).show() })
    }

    private fun setSpinner(spinner: Spinner, value: String) {
        val adapter = spinner.adapter
        for (i in 0 until adapter.count) {
            if (adapter.getItem(i).toString() == value) {
                spinner.setSelection(i)
                return
            }
        }
    }
}