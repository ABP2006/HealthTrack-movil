package com.example.healthtrack.ui.auth

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.healthtrack.data.preferences.AppPreferences
import com.example.healthtrack.data.repository.HealthRepository
import com.example.healthtrack.MainActivity
import com.example.healthtrack.databinding.ActivityPerfilBinding
import com.example.healthtrack.ui.profile.EditProfileActivity
import com.google.firebase.auth.FirebaseAuth

class PerfilActivity : AppCompatActivity() {

    private lateinit var binding: ActivityPerfilBinding
    private lateinit var auth: FirebaseAuth
    private val repo = HealthRepository()

    override fun onCreate(savedInstanceState: Bundle?) {
        AppPreferences.apply(this)
        super.onCreate(savedInstanceState)
        binding = ActivityPerfilBinding.inflate(layoutInflater)
        setContentView(binding.root)

        auth = FirebaseAuth.getInstance()
        binding.btnBack.setOnClickListener { finish() }
        setupPreferencesRows()
        loadProfile()

        binding.btnEditarPerfil.setOnClickListener {
            startActivity(Intent(this, EditProfileActivity::class.java))
        }

        binding.btnLogout.setOnClickListener {
            auth.signOut()
            val intent = Intent(this, MainActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
        }
    }

    override fun onResume() {
        super.onResume()
        loadProfile()
    }

    private fun setupPreferencesRows() {
        binding.tvTema.text = if (AppPreferences.isDark(this)) "Oscuro" else "Claro"

        binding.rowTema.setOnClickListener {
            val dark = !AppPreferences.isDark(this)
            AppPreferences.setDark(this, dark)
            binding.tvTema.text = if (dark) "Oscuro" else "Claro"
            Toast.makeText(this, "Tema actualizado", Toast.LENGTH_SHORT).show()
        }
    }

    private fun loadProfile() {
        val email = auth.currentUser?.email ?: "usuario@correo.com"
        binding.tvEmail.text = email
        binding.tvIniciales.text = email.substringBefore("@").take(2).uppercase()

        repo.loadProfile(profileLoaded@{ profile ->
            if (profile == null) return@profileLoaded
            binding.tvEmail.text = profile.correo.ifBlank { email }
            binding.tvIniciales.text = profile.initials()
            binding.tvCodigoPaciente.text = if (profile.codigoPaciente.isBlank()) {
                "Clave: no asignada"
            } else {
                "Clave: ${profile.codigoPaciente}"
            }
            binding.tvDatosPaciente.text = buildString {
                append(profile.rol.replaceFirstChar { it.uppercase() })
                if (profile.edad != null) append(" · ${profile.edad} anos")
                if (profile.sexo.isNotBlank()) append(" · ${profile.sexo}")
                if (profile.estaturaCm != null) append(" · ${profile.estaturaCm.toInt()} cm")
                if (profile.condicion.isNotBlank()) append("\n${profile.condicion}")
                if (profile.ciudad.isNotBlank()) append(" · ${profile.ciudad}")
            }
        }, {
            Toast.makeText(this, "No se pudo cargar el perfil", Toast.LENGTH_SHORT).show()
        })
    }
}