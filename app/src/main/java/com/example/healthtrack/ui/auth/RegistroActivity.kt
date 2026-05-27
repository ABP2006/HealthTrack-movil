package com.example.healthtrack.ui.auth

import android.R
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import androidx.appcompat.app.AppCompatActivity
import com.example.healthtrack.data.preferences.AppPreferences
import com.example.healthtrack.data.repository.HealthRepository
import com.example.healthtrack.data.repository.UserProfile
import com.example.healthtrack.databinding.ActivityRegistroBinding
import com.example.healthtrack.ui.home.FamiliarHomeActivity
import com.example.healthtrack.ui.home.HomeActivity
import com.google.firebase.auth.FirebaseAuth

class RegistroActivity : AppCompatActivity() {

    private lateinit var binding: ActivityRegistroBinding
    private lateinit var auth: FirebaseAuth
    private val repo = HealthRepository()

    override fun onCreate(savedInstanceState: Bundle?) {
        AppPreferences.apply(this)
        super.onCreate(savedInstanceState)
        binding = ActivityRegistroBinding.inflate(layoutInflater)
        setContentView(binding.root)

        auth = FirebaseAuth.getInstance()
        binding.btnBack.setOnClickListener { finish() }

        configurarSpinners()
        binding.rgRol.setOnCheckedChangeListener { _, _ -> actualizarCamposPaciente() }
        actualizarCamposPaciente()

        binding.btnRegistrar.setOnClickListener { registrar() }
    }

    private fun configurarSpinners() {
        binding.spSexo.adapter = ArrayAdapter(
            this,
            R.layout.simple_spinner_dropdown_item,
            listOf("Femenino", "Masculino", "Otro", "Prefiero no decir")
        )
        binding.spCondicion.adapter = ArrayAdapter(
            this,
            R.layout.simple_spinner_dropdown_item,
            listOf("Hipertensión", "Diabetes", "Obesidad", "Cardiopatía", "Otra")
        )
    }


    private fun actualizarCamposPaciente() {
        val esPaciente = rolSeleccionado() == "paciente"
        binding.boxPaciente.visibility = if (esPaciente) View.VISIBLE else View.GONE
    }

    private fun rolSeleccionado(): String = when (binding.rgRol.checkedRadioButtonId) {
        binding.rbFamiliar.id -> "familiar"
        else -> "paciente"
    }

    private fun registrar() {
        val nombre = binding.etNombre.text.toString().trim()
        val email = binding.etEmail.text.toString().trim()
        val password = binding.etPassword.text.toString().trim()
        val confirmar = binding.etConfirmar.text.toString().trim()
        val rol = rolSeleccionado()

        // Validaciones básicas
        if (nombre.isEmpty() || email.isEmpty() || password.isEmpty()) {
            mostrarError("Nombre, correo y contraseña son obligatorios.")
            return
        }
        if (password != confirmar) {
            mostrarError("Las contraseñas no coinciden.")
            return
        }
        if (password.length < 6) {
            mostrarError("La contraseña debe tener al menos 6 caracteres.")
            return
        }

        binding.btnRegistrar.isEnabled = false
        binding.btnRegistrar.text = "Creando cuenta..."

        auth.createUserWithEmailAndPassword(email, password)
            .addOnSuccessListener { result ->
                val uid = result.user?.uid.orEmpty()
                val perfil = UserProfile(
                    uid = uid,
                    nombre = nombre,
                    correo = email,
                    rol = rol,
                    activo = true,
                    // Campos extra solo para pacientes
                    edad = if (rol == "paciente") binding.etEdad.text.toString()
                        .toIntOrNull() else null,
                    sexo = if (rol == "paciente") binding.spSexo.selectedItem.toString() else "",
                    estaturaCm = if (rol == "paciente") binding.etEstatura.text.toString()
                        .toDoubleOrNull() else null,
                    ciudad = binding.etCiudad.text.toString().trim(),
                    condicion = if (rol == "paciente") binding.spCondicion.selectedItem.toString() else ""
                )

                repo.saveProfile(perfil, {
                    irAPantallaPrincipal(rol)
                }, {
                    resetearBoton()
                    mostrarError("Cuenta creada, pero no se pudo guardar el perfil.")
                })
            }
            .addOnFailureListener {
                resetearBoton()
                mostrarError("No se pudo crear la cuenta. Revisa el correo o la contraseña.")
            }
    }

    private fun irAPantallaPrincipal(rol: String) {
        val destino = if (rol == "familiar") {
            FamiliarHomeActivity::class.java   // <-- pantalla del familiar
        } else {
            HomeActivity::class.java           // <-- pantalla del paciente
        }
        startActivity(Intent(this, destino))
        finish()
    }

    private fun resetearBoton() {
        binding.btnRegistrar.isEnabled = true
        binding.btnRegistrar.text = "Crear cuenta"
    }

    private fun mostrarError(msg: String) {
        binding.tvError.text = msg
        binding.tvError.visibility = View.VISIBLE
    }
}