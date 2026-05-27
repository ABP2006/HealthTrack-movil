package com.example.healthtrack.ui.home

import android.app.AlertDialog
import android.content.Intent
import android.graphics.Typeface
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.healthtrack.data.preferences.AppPreferences
import com.example.healthtrack.ui.detail.DetallePacienteActivity
import com.example.healthtrack.data.repository.HealthRepository
import com.example.healthtrack.MainActivity
import com.example.healthtrack.ui.auth.PerfilActivity
import com.example.healthtrack.R
import com.example.healthtrack.databinding.ActivityFamiliarHomeBinding
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import java.util.Date


class FamiliarHomeActivity : AppCompatActivity() {

    private lateinit var binding: ActivityFamiliarHomeBinding
    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()
    private val repo = HealthRepository()

    override fun onCreate(savedInstanceState: Bundle?) {
        AppPreferences.apply(this)
        super.onCreate(savedInstanceState)
        binding = ActivityFamiliarHomeBinding.inflate(layoutInflater)
        setContentView(binding.root)

        cargarSaludo()
        cargarPacientesVinculados()

        binding.btnVincular.setOnClickListener {
            mostrarDialogoVincular()
        }

        binding.btnNavPerfil.setOnClickListener {
            startActivity(Intent(this, PerfilActivity::class.java))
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
        cargarPacientesVinculados()
    }

    private fun cargarSaludo() {
        repo.loadProfile({ profile ->
            val nombre = profile?.nombre?.ifBlank { "Familiar" } ?: "Familiar"
            binding.tvSaludo.text = "Hola, $nombre"
            binding.tvAvatar.text = profile?.initials() ?: "HT"
        }, {
            binding.tvSaludo.text = "Hola"
        })
    }

    private fun cargarPacientesVinculados() {
        val uid = auth.currentUser?.uid ?: return
        binding.listaPacientes.removeAllViews()
        binding.tvCargando.visibility = View.VISIBLE


        db.collection("relaciones")
            .whereEqualTo("familiarUid", uid)
            .get()
            .addOnSuccessListener { result ->
                binding.tvCargando.visibility = View.GONE
                if (result.isEmpty) {
                    mostrarListaVacia()
                    return@addOnSuccessListener
                }
                binding.tvContador.text = "${result.size()} paciente(s) vinculado(s)"
                result.documents.forEach { doc ->
                    val nombre    = doc.getString("nombrePaciente") ?: "Paciente"
                    val codigo    = doc.getString("codigoPaciente") ?: "-"
                    val condicion = doc.getString("condicion") ?: ""
                    val pacienteUid = doc.getString("pacienteUid") ?: ""
                    agregarTarjetaPaciente(nombre, codigo, condicion, pacienteUid)
                }
            }
            .addOnFailureListener {
                binding.tvCargando.visibility = View.GONE
                mostrarListaVacia()
                binding.tvError.text = "No se pudieron cargar los pacientes."
                binding.tvError.visibility = View.VISIBLE
            }
    }

    private fun agregarTarjetaPaciente(
        nombre: String,
        codigo: String,
        condicion: String,
        pacienteUid: String
    ) {
        val tarjeta = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(16), dp(14), dp(16), dp(14))
            background = getDrawable(R.drawable.bg_card)
            val params = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            params.bottomMargin = dp(10)
            layoutParams = params
        }

        val columnaTexto = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }

        val tvNombre = TextView(this).apply {
            text = nombre
            textSize = 15f
            setTextColor(getColor(R.color.light_text_primary))
            setTypeface(null, Typeface.BOLD)
        }

        val tvDetalle = TextView(this).apply {
            text = buildString {
                append("Código: $codigo")
                if (condicion.isNotBlank()) append(" · $condicion")
            }
            textSize = 12f
            setTextColor(getColor(R.color.light_text_muted))
        }

        columnaTexto.addView(tvNombre)
        columnaTexto.addView(tvDetalle)

        val flecha = TextView(this).apply {
            text = "›"
            textSize = 22f
            setTextColor(getColor(R.color.light_text_primary))
        }

        tarjeta.addView(columnaTexto)
        tarjeta.addView(flecha)

        tarjeta.setOnClickListener {
            val intent = Intent(this, DetallePacienteActivity::class.java)
            intent.putExtra("pacienteUid", pacienteUid)
            intent.putExtra("nombrePaciente", nombre)
            intent.putExtra("condicion", condicion)
            intent.putExtra("codigo", codigo)
            startActivity(intent)
        }

        binding.listaPacientes.addView(tarjeta)
    }

    private fun mostrarListaVacia() {
        binding.tvContador.text = "0 pacientes vinculados"
        val tvVacio = TextView(this).apply {
            text = "Todavía no tienes pacientes vinculados.\nToca \"Vincular paciente\" y usa el código de tu familiar."
            textSize = 13f
            setTextColor(getColor(R.color.light_text_muted))
            gravity = Gravity.CENTER
            setPadding(0, dp(20), 0, dp(20))
        }
        binding.listaPacientes.addView(tvVacio)
    }


    private fun mostrarDialogoVincular() {
        val dialogo = AlertDialog.Builder(this)
        val input = EditText(this).apply {
            hint = "Ej: HT-CAR-1234"
            inputType = InputType.TYPE_CLASS_TEXT or
                    InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS
            setPadding(dp(16), dp(12), dp(16), dp(12))
        }
        dialogo.setTitle("Vincular paciente")
        dialogo.setMessage("Escribe el código HealthTrack del paciente:")
        dialogo.setView(input)
        dialogo.setPositiveButton("Vincular") { _, _ ->
            val codigo = input.text.toString().trim().uppercase()
            if (codigo.isBlank()) return@setPositiveButton
            buscarYVincularPaciente(codigo)
        }
        dialogo.setNegativeButton("Cancelar", null)
        dialogo.show()
    }

    private fun buscarYVincularPaciente(codigo: String) {
        binding.tvError.visibility = View.GONE
        db.collection("users").whereEqualTo("codigoPaciente", codigo).limit(1).get()
            .addOnSuccessListener { result ->
                if (result.isEmpty) {
                    binding.tvError.text = "No se encontró ningún paciente con ese código."
                    binding.tvError.visibility = View.VISIBLE
                    return@addOnSuccessListener
                }
                val pacienteDoc  = result.documents[0]
                val pacienteUid  = pacienteDoc.id
                val nombre       = pacienteDoc.getString("nombre") ?: "Paciente"
                val condicion    = pacienteDoc.getString("condicion") ?: ""
                val familiarUid  = auth.currentUser?.uid ?: return@addOnSuccessListener

                val vinculo = hashMapOf(
                    "familiarUid"    to familiarUid,
                    "pacienteUid"    to pacienteUid,
                    "nombrePaciente" to nombre,
                    "codigoPaciente" to codigo,
                    "condicion"      to condicion,
                    "vinculadoEn"    to Timestamp(Date())
                )

                val docId = "${familiarUid}_${pacienteUid}"

                db.collection("relaciones").document(docId).set(vinculo)
                    .addOnSuccessListener {
                        cargarPacientesVinculados()
                        Toast.makeText(
                            this, "Paciente vinculado exitosamente", Toast.LENGTH_SHORT
                        ).show()
                    }
                    .addOnFailureListener {
                        binding.tvError.text = "No se pudo guardar el vínculo. Intenta de nuevo."
                        binding.tvError.visibility = View.VISIBLE
                    }
            }
            .addOnFailureListener {
                binding.tvError.text = "Error al buscar el código. Revisa tu conexión."
                binding.tvError.visibility = View.VISIBLE
            }
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()
}