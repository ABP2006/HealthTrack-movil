package com.example.healthtrack

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import com.example.healthtrack.data.preferences.AppPreferences
import com.example.healthtrack.data.repository.HealthRepository
import com.example.healthtrack.databinding.ActivityMainBinding
import com.example.healthtrack.ui.auth.RegistroActivity
import com.example.healthtrack.ui.home.FamiliarHomeActivity
import com.example.healthtrack.ui.home.HomeActivity
import com.google.firebase.auth.FirebaseAuth


class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var auth: FirebaseAuth
    private val repo = HealthRepository()

    override fun onCreate(savedInstanceState: Bundle?) {
        AppPreferences.apply(this)
        super.onCreate(savedInstanceState)

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        auth = FirebaseAuth.getInstance()

        if (auth.currentUser != null) {
            irAPantallaPrincipalSegunRol()
            return
        }

        binding.btnLogin.setOnClickListener {
            val email = binding.etEmail.text.toString().trim()
            val password = binding.etPassword.text.toString().trim()

            if (email.isEmpty() || password.isEmpty()) {
                mostrarError("Por favor llena todos los campos")
                return@setOnClickListener
            }

            binding.btnLogin.isEnabled = false
            binding.btnLogin.text = "Entrando..."

            auth.signInWithEmailAndPassword(email, password)
                .addOnSuccessListener {
                    irAPantallaPrincipalSegunRol()
                }
                .addOnFailureListener {
                    binding.btnLogin.isEnabled = true
                    binding.btnLogin.text = "Entrar"
                    mostrarError("Correo o contraseña incorrectos")
                }
        }

        binding.tvRegister.setOnClickListener {
            startActivity(Intent(this, RegistroActivity::class.java))
        }
    }

    private fun irAPantallaPrincipalSegunRol() {
        repo.loadProfile({ perfil ->
            val destino = if (perfil?.rol == "familiar") {
                FamiliarHomeActivity::class.java   // familiar → su pantalla
            } else {
                HomeActivity::class.java           // paciente (o rol desconocido) → pantalla paciente
            }
            startActivity(Intent(this, destino))
            finish()
        }, {
            startActivity(Intent(this, HomeActivity::class.java))
            finish()
        })
    }

    private fun mostrarError(mensaje: String) {
        binding.tvError.text = mensaje
        binding.tvError.visibility = View.VISIBLE
    }
}