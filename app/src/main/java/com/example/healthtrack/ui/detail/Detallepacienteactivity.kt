package com.example.healthtrack.ui.detail

import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.example.healthtrack.data.preferences.AppPreferences
import com.example.healthtrack.data.repository.HealthMetric
import com.example.healthtrack.R
import com.example.healthtrack.databinding.ActivityDetallePacienteBinding
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale


class DetallePacienteActivity : AppCompatActivity() {

    private lateinit var binding: ActivityDetallePacienteBinding
    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()
    private val formatter = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale("es", "MX"))

    private var pacienteUid = ""
    private var nombrePaciente = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        AppPreferences.apply(this)
        super.onCreate(savedInstanceState)
        binding = ActivityDetallePacienteBinding.inflate(layoutInflater)
        setContentView(binding.root)

        pacienteUid = intent.getStringExtra("pacienteUid") ?: ""
        nombrePaciente = intent.getStringExtra("nombrePaciente") ?: "Paciente"
        val condicion = intent.getStringExtra("condicion") ?: ""
        val codigo = intent.getStringExtra("codigo") ?: "-"

        binding.tvNombrePaciente.text = nombrePaciente
        binding.tvCondicion.text = condicion.ifBlank { "Sin condición registrada" }
        binding.tvCodigo.text = "Código: $codigo"
        binding.tvAyudaRol.text = "Vista familiar: revisa el estado general y presta atención a las alertas."


        if (pacienteUid.isBlank()) {
            mostrarVacio()
            return
        }

        cargarMetricas()
        cargarMedicamentos()
    }

    private fun cargarMetricas() {
        db.collection("users").document(pacienteUid)
            .collection("metricas")
            .orderBy("fecha", Query.Direction.DESCENDING)
            .limit(10)
            .get()
            .addOnSuccessListener { result ->
                if (result.isEmpty) {
                    mostrarVacio()
                    return@addOnSuccessListener
                }

                val metricas = result.documents.map { doc ->
                    HealthMetric(
                        id = doc.id,
                        fecha = doc.getTimestamp("fecha") ?: Timestamp(Date()),
                        presionSistolica = doc.getLong("presionSistolica")?.toInt(),
                        presionDiastolica = doc.getLong("presionDiastolica")?.toInt(),
                        glucosa = doc.getLong("glucosa")?.toInt(),
                        peso = doc.getDouble("peso"),
                        imc = doc.getDouble("imc"),
                        frecuenciaCardiaca = doc.getLong("frecuenciaCardiaca")?.toInt(),
                        nota = doc.getString("nota").orEmpty(),
                        nivelAlerta = doc.getString("nivelAlerta").orEmpty().ifBlank { "normal" },
                        recomendacion = doc.getString("recomendacion").orEmpty()
                    )
                }

                mostrarResumenMetricas(metricas)
                mostrarHistorial(metricas)
            }
            .addOnFailureListener {
                mostrarVacio()
                binding.tvMensaje.text = "No se pudieron cargar las métricas. Revisa tu conexión."
                binding.tvMensaje.visibility = View.VISIBLE
            }
    }


    private fun mostrarResumenMetricas(metricas: List<HealthMetric>) {
        if (metricas.isEmpty()) {
            mostrarVacio()
            return
        }

        val ultimaPresion = metricas.firstOrNull { it.presionSistolica != null && it.presionDiastolica != null }
        val ultimaGlucosa = metricas.firstOrNull { it.glucosa != null }
        val ultimoCorazon = metricas.firstOrNull { it.frecuenciaCardiaca != null }
        val ultimoPeso    = metricas.firstOrNull { it.peso != null }

        val masReciente = metricas.first()


        binding.tvPresion.text = if (ultimaPresion != null)
            "${ultimaPresion.presionSistolica}/${ultimaPresion.presionDiastolica}"
        else "--/--"

        binding.tvGlucosa.text = ultimaGlucosa?.glucosa?.toString() ?: "--"

        binding.tvPulso.text = ultimoCorazon?.frecuenciaCardiaca?.toString() ?: "--"
        binding.tvImc.text = ultimoPeso?.imc?.toString() ?: "--"

        val (textoAlerta, colorAlerta) = when (masReciente.nivelAlerta) {
            "atencion" -> "⚠ Atención requerida" to getColor(R.color.light_danger)
            "cuidado" -> "⚡ Con cuidado" to getColor(R.color.light_warning)
            else -> "✓ Estable" to getColor(R.color.light_success)
        }
        binding.tvAlerta.text = textoAlerta
        binding.tvAlerta.setTextColor(colorAlerta)

        // 4. ASIGNACIÓN DEL TEXTO DE RECOMENDACIÓN
        binding.tvRecomendacion.text = recomendacionParaFamiliar(masReciente)
    }


    private fun mostrarHistorial(metricas: List<HealthMetric>) {
        binding.contenedorHistorial.removeAllViews()
        if (metricas.isEmpty()) return

        metricas.forEach { metrica ->
            val fecha = formatter.format(metrica.fecha.toDate())
            val detalle = buildString {
                append("PA ${metrica.presionSistolica ?: "-"}/${metrica.presionDiastolica ?: "-"}")
                append(" · Glucosa ${metrica.glucosa ?: "-"}")
                append(" · Pulso ${metrica.frecuenciaCardiaca ?: "-"}")
                append(" · IMC ${metrica.imc ?: "-"}")
            }
            val colorAlerta = when (metrica.nivelAlerta) {
                "atencion" -> getColor(R.color.light_danger)
                "cuidado" -> getColor(R.color.light_warning)
                else -> getColor(R.color.light_success)
            }

            val fila = layoutInflater.inflate(R.layout.item_metrica_row, binding.contenedorHistorial, false)
            fila.findViewById<TextView>(R.id.tvFechaMetrica).text = fecha
            fila.findViewById<TextView>(R.id.tvDetalleMetrica).text = detalle
            val tvBadge = fila.findViewById<TextView>(R.id.tvAlertaMetrica)
            tvBadge.text = when (metrica.nivelAlerta) {
                "atencion" -> "Atención"
                "cuidado" -> "Cuidado"
                else -> "Normal"
            }
            tvBadge.setTextColor(colorAlerta)
            binding.contenedorHistorial.addView(fila)
        }
    }


    private fun cargarMedicamentos() {
        db.collection("users").document(pacienteUid)
            .collection("medicamentos")
            .whereEqualTo("activo", true)
            .get()
            .addOnSuccessListener { result ->
                binding.contenedorMedicamentos.removeAllViews()
                if (result.isEmpty) {
                    val tvVacio = TextView(this).apply {
                        text = "El paciente no tiene medicamentos registrados."
                        textSize = 13f
                        setTextColor(getColor(R.color.light_text_muted))
                    }
                    binding.contenedorMedicamentos.addView(tvVacio)
                    return@addOnSuccessListener
                }

                result.documents.forEach { doc ->
                    val nombre = doc.getString("nombre") ?: "Medicamento"
                    val dosis = doc.getString("dosis") ?: ""
                    val frecuencia = doc.getString("frecuencia") ?: "Sin frecuencia"
                    val hora = doc.getString("hora") ?: "Sin hora"

                    val fila = layoutInflater.inflate(R.layout.item_medicamento_row, binding.contenedorMedicamentos, false)
                    fila.findViewById<TextView>(R.id.tvNombreMed).text =
                        "$nombre${if (dosis.isNotBlank()) " - $dosis" else ""}"
                    fila.findViewById<TextView>(R.id.tvDetalleMed).text = "$frecuencia · $hora"
                    binding.contenedorMedicamentos.addView(fila)
                }
            }
            .addOnFailureListener {
            }
    }


    private fun mostrarVacio() {
        binding.tvPresion.text = "--/--"
        binding.tvGlucosa.text = "--"
        binding.tvPulso.text = "--"
        binding.tvImc.text = "--"
        binding.tvAlerta.text = "Sin registros"
        binding.tvAlerta.setTextColor(getColor(R.color.light_text_muted))
        binding.tvRecomendacion.text = "El paciente aún no tiene métricas registradas."
    }

    private fun recomendacionParaFamiliar(metrica: HealthMetric): String {
        val base = metrica.recomendacion.ifBlank { "Sin recomendación disponible." }
        return when (metrica.nivelAlerta) {
            "normal" -> "El estado registrado se ve estable. $base"
            "cuidado" -> "Hay valores que conviene vigilar. Acompaña al paciente y revisen otra medición. $base"
            "atencion" -> "Hay una alerta importante. Si el paciente se siente mal, busquen apoyo médico. $base"
            else -> base
        }
    }
}