package com.example.healthtrack.data.repository

import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import java.util.Date
import java.util.Locale
import java.util.Random

data class UserProfile(
    val uid: String = "",
    val nombre: String = "",
    val correo: String = "",
    val rol: String = "paciente",
    val activo: Boolean = true,
    val edad: Int? = null,
    val sexo: String = "",
    val estaturaCm: Double? = null,
    val ciudad: String = "",
    val condicion: String = "",
    val codigoPaciente: String = ""
) {
    fun initials(): String {
        val parts = nombre.trim().split(" ").filter { it.isNotBlank() }
        if (parts.isEmpty()) return "HT"
        if (parts.size == 1) return parts[0].take(2).uppercase()
        return (parts[0].take(1) + parts[1].take(1)).uppercase()
    }
}

data class HealthMetric(
    val id: String = "",
    val fecha: Timestamp = Timestamp(Date()),
    val presionSistolica: Int? = null,
    val presionDiastolica: Int? = null,
    val glucosa: Int? = null,
    val peso: Double? = null,
    val imc: Double? = null,
    val frecuenciaCardiaca: Int? = null,
    val nota: String = "",
    val nivelAlerta: String = "normal",
    val recomendacion: String = ""
)

class HealthRepository {
    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()

    fun currentUid(): String? = auth.currentUser?.uid

    fun loadProfile(onSuccess: (UserProfile?) -> Unit, onError: (Exception) -> Unit) {
        val uid = currentUid() ?: return onSuccess(null)
        db.collection("users").document(uid).get()
            .addOnSuccessListener { doc ->
                if (!doc.exists()) {
                    onSuccess(null)
                    return@addOnSuccessListener
                }
                onSuccess(
                    UserProfile(
                        uid = uid,
                        nombre = doc.getString("nombre").orEmpty(),
                        correo = doc.getString("correo").orEmpty(),
                        rol = doc.getString("rol").orEmpty().ifBlank { "paciente" },
                        activo = doc.getBoolean("activo") ?: true,
                        edad = doc.getLong("edad")?.toInt(),
                        sexo = doc.getString("sexo").orEmpty(),
                        estaturaCm = doc.getDouble("estaturaCm"),
                        ciudad = doc.getString("ciudad").orEmpty(),
                        condicion = doc.getString("condicion").orEmpty(),
                        codigoPaciente = doc.getString("codigoPaciente").orEmpty()
                    )
                )
            }
            .addOnFailureListener(onError)
    }

    fun saveProfile(profile: UserProfile, onSuccess: () -> Unit, onError: (Exception) -> Unit) {
        val uid = profile.uid.ifBlank { currentUid().orEmpty() }
        val code = if (profile.rol == "paciente" && profile.codigoPaciente.isBlank()) {
            generatePatientCode(profile.nombre)
        } else {
            profile.codigoPaciente
        }
        val data = hashMapOf<String, Any?>(
            "nombre" to profile.nombre,
            "correo" to profile.correo,
            "rol" to profile.rol,
            "activo" to profile.activo,
            "creadoEn" to Timestamp(Date()),
            "edad" to profile.edad,
            "sexo" to profile.sexo,
            "estaturaCm" to profile.estaturaCm,
            "ciudad" to profile.ciudad,
            "condicion" to profile.condicion,
            "codigoPaciente" to code
        )
        db.collection("users").document(uid).set(data)
            .addOnSuccessListener { onSuccess() }
            .addOnFailureListener(onError)
    }

    fun saveMetric(metric: HealthMetric, onSuccess: () -> Unit, onError: (Exception) -> Unit) {
        val uid = currentUid() ?: return onError(IllegalStateException("No hay sesion activa"))
        loadProfile({ profile ->
            val finalMetric = evaluateMetric(metric, profile)
            val data = hashMapOf<String, Any?>(
                "fecha" to Timestamp(Date()),
                "presionSistolica" to finalMetric.presionSistolica,
                "presionDiastolica" to finalMetric.presionDiastolica,
                "glucosa" to finalMetric.glucosa,
                "peso" to finalMetric.peso,
                "imc" to finalMetric.imc,
                "frecuenciaCardiaca" to finalMetric.frecuenciaCardiaca,
                "nota" to finalMetric.nota,
                "nivelAlerta" to finalMetric.nivelAlerta,
                "recomendacion" to finalMetric.recomendacion
            )
            db.collection("users").document(uid).collection("metricas").add(data)
                .addOnSuccessListener {
                    if (finalMetric.nivelAlerta != "normal") saveAlert(uid, finalMetric)
                    onSuccess()
                }
                .addOnFailureListener(onError)
        }, onError)
    }

    fun loadLatestMetrics(onSuccess: (List<HealthMetric>) -> Unit, onError: (Exception) -> Unit) {
        val uid = currentUid() ?: return onSuccess(emptyList())
        db.collection("users").document(uid).collection("metricas")
            .orderBy("fecha", Query.Direction.DESCENDING)
            .limit(10)
            .get()
            .addOnSuccessListener { result ->
                onSuccess(result.documents.map { doc ->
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
                })
            }
            .addOnFailureListener(onError)
    }

    private fun saveAlert(uid: String, metric: HealthMetric) {
        val data = hashMapOf<String, Any?>(
            "fecha" to Timestamp(Date()),
            "nivel" to metric.nivelAlerta,
            "titulo" to if (metric.nivelAlerta == "atencion") "Atencion requerida" else "Valor para cuidar",
            "mensaje" to metric.recomendacion,
            "recomendacion" to metric.recomendacion,
            "metricaId" to metric.id,
            "vista" to false
        )
        db.collection("users").document(uid).collection("alertas").add(data)
    }

    private fun evaluateMetric(metric: HealthMetric, profile: UserProfile?): HealthMetric {
        var level = "normal"
        val recommendations = mutableListOf<String>()
        val bmi = calculateBmi(metric.peso, profile?.estaturaCm)

        val sys = metric.presionSistolica
        val dia = metric.presionDiastolica
        if (sys != null || dia != null) {
            if ((sys ?: 0) >= 180 || (dia ?: 0) >= 120) {
                level = "atencion"
                recommendations.add("Presion muy alta: descansa y contacta a tu medico si se mantiene.")
            } else if ((sys ?: 0) >= 140 || (dia ?: 0) >= 90) {
                if (level != "atencion") level = "cuidado"
                recommendations.add("Presion elevada: reduce sodio y registra otra medicion.")
            }
        }

        metric.glucosa?.let {
            if (it >= 250) {
                level = "atencion"
                recommendations.add("Glucosa muy alta: evita azucar y consulta a tu medico si no baja.")
            } else if (it >= 140) {
                if (level != "atencion") level = "cuidado"
                recommendations.add("Glucosa alta: toma agua, evita alimentos azucarados y monitorea.")
            }
            Unit
        }

        bmi?.let {
            if (it >= 30) {
                if (level != "atencion") level = "cuidado"
                recommendations.add("IMC elevado: prioriza actividad ligera y seguimiento nutricional.")
            }
            Unit
        }

        metric.frecuenciaCardiaca?.let {
            if (it >= 120 || it in 1..49) {
                if (level != "atencion") level = "cuidado"
                recommendations.add("Pulso fuera de rango: descansa y vuelve a medir.")
            }
            Unit
        }

        if (recommendations.isEmpty()) {
            recommendations.add("Tus valores registrados se ven estables. Sigue monitoreando tu salud.")
        }
        return metric.copy(imc = bmi, nivelAlerta = level, recomendacion = recommendations.joinToString(" "))
    }

    private fun calculateBmi(weight: Double?, heightCm: Double?): Double? {
        if (weight == null || heightCm == null || heightCm <= 0.0) return null
        val meters = heightCm / 100.0
        return String.format(Locale.US, "%.1f", weight / (meters * meters)).toDouble()
    }

    private fun generatePatientCode(name: String): String {
        val clean = name.filter { it.isLetter() }.uppercase().ifBlank { "PAC" }
        val prefix = if (clean.length < 3) "PAC" else clean.take(3)
        val value = 1000 + Random().nextInt(9000)
        return "HT-$prefix-$value"
    }
}
