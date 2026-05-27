package com.example.healthtrack.api.openfda

import android.os.Handler
import android.os.Looper
import org.json.JSONArray
import org.json.JSONObject
import java.net.URL
import java.net.URLEncoder
import kotlin.concurrent.thread


class OpenFdaApiService {


    private val diccionario = mapOf(
        "metformina"        to "metformin",
        "insulina"          to "insulin",
        "glibenclamida"     to "glibenclamide",
        "sitagliptina"      to "sitagliptin",
        "empagliflozina"    to "empagliflozin",
        "dapagliflozina"    to "dapagliflozin",
        "liraglutida"       to "liraglutide",
        "losartan"          to "losartan",
        "enalapril"         to "enalapril",
        "amlodipino"        to "amlodipine",
        "captopril"         to "captopril",
        "hidroclorotiazida" to "hydrochlorothiazide",
        "valsartan"         to "valsartan",
        "telmisartan"       to "telmisartan",
        "ramipril"          to "ramipril",
        "atorvastatina"     to "atorvastatin",
        "simvastatina"      to "simvastatin",
        "rosuvastatina"     to "rosuvastatin",
        "aspirina"          to "aspirin",
        "clopidogrel"       to "clopidogrel",
        "warfarina"         to "warfarin",
        "bisoprolol"        to "bisoprolol",
        "carvedilol"        to "carvedilol",
        "digoxina"          to "digoxin",
        "metoprolol"        to "metoprolol",
        "paracetamol"       to "acetaminophen",
        "ibuprofeno"        to "ibuprofen",
        "naproxeno"         to "naproxen",
        "diclofenaco"       to "diclofenac",
        "meloxicam"         to "meloxicam",
        "celecoxib"         to "celecoxib",
        "omeprazol"         to "omeprazole",
        "amoxicilina"       to "amoxicillin",
        "azitromicina"      to "azithromycin",
        "levotiroxina"      to "levothyroxine",
        "prednisona"        to "prednisone",
        "loratadina"        to "loratadine",
        "cetirizina"        to "cetirizine",
        "clonazepam"        to "clonazepam",
        "alprazolam"        to "alprazolam"
    )


    private val infoCurada = mapOf(
        "metformina"     to "Antidiabético oral de primera línea. Ayuda al cuerpo a usar mejor la insulina. Tómala siempre con alimentos para reducir malestar estomacal.",
        "losartan"       to "Antihipertensivo que relaja los vasos sanguíneos. Tómalo a la misma hora cada día y evita suplementos de potasio sin indicación médica.",
        "atorvastatina"  to "Reduce el colesterol LDL y protege el corazón. Se toma por la noche. Evita el jugo de toronja porque altera su absorción.",
        "enalapril"      to "Antihipertensivo que relaja los vasos sanguíneos. Una tos seca es un efecto secundario común; coméntalo con tu médico si ocurre.",
        "amlodipino"     to "Antihipertensivo bloqueador de calcio. Puede causar leve hinchazón en los pies al inicio del tratamiento.",
        "paracetamol"    to "Analgésico y antipirético de uso común. No superes 4 g al día y evita combinarlo con alcohol.",
        "aspirina"       to "En dosis bajas (100 mg) protege el corazón evitando coágulos. En dosis altas alivia el dolor. No usar en menores de 16 años.",
        "omeprazol"      to "Reduce el ácido estomacal. Tómalo 30 min antes del desayuno. El uso prolongado puede reducir la absorción de calcio y magnesio.",
        "levotiroxina"   to "Hormona tiroidea sintética. Tómala en ayunas 30–60 min antes del desayuno, separada de calcio o antiácidos.",
        "bisoprolol"     to "Betabloqueador para hipertensión e insuficiencia cardíaca. No suspendas el tratamiento de golpe.",
        "metoprolol"     to "Betabloqueador para hipertensión y arritmias. No lo suspendas abruptamente; reduce la dosis gradualmente.",
        "warfarina"      to "Anticoagulante oral. Requiere control regular del INR. Las verduras verdes (vitamina K) pueden alterar su efecto.",
        "sitagliptina"   to "Antidiabético con bajo riesgo de hipoglucemia. Estimula insulina solo cuando la glucosa está alta.",
        "empagliflozina" to "Antidiabético que elimina glucosa por la orina. También protege el riñón y el corazón. Mantén buena hidratación.",
        "carvedilol"     to "Betabloqueador para insuficiencia cardíaca. Tómalo con alimentos. Puede causar mareo al levantarse al inicio.",
        "ibuprofeno"     to "Antiinflamatorio y analgésico. Tómalo siempre con alimentos. Evitarlo en hipertensión, enfermedad renal o úlcera gástrica.",
        "losartan"       to "Antihipertensivo ARB. Protege también el riñón en pacientes diabéticos. No combinar con AINEs de forma habitual."
    )

    fun searchDrug(
        query: String,
        condicion: String = "",
        onResult: (String) -> Unit
    ) {
        thread {
            val resultado = obtenerInfo(query.trim(), condicion)
            Handler(Looper.getMainLooper()).post { onResult(resultado) }
        }
    }

    private fun obtenerInfo(query: String, condicion: String): String {
        if (query.isBlank()) return "Escribe el nombre de un medicamento para consultar."

        val queryNorm  = query.lowercase()
        val nombreFda  = diccionario[queryNorm] ?: query

        // 1. Intentar FDA
        return try {
            val textoCrudo = consultarFda(nombreFda)
            if (textoCrudo != null) {
                val resumen = resumirConClaude(query, textoCrudo, condicion)
                formatearConConsejo(resumen, query, condicion)
            } else {
                usarFallback(queryNorm, query, condicion)
            }
        } catch (_: Exception) {
            usarFallback(queryNorm, query, condicion)
        }
    }

    private fun consultarFda(nombreFda: String): String? {
        val busqueda = "openfda.brand_name:\"$nombreFda\" OR openfda.generic_name:\"$nombreFda\" OR openfda.substance_name:\"$nombreFda\""
        val url = "https://api.fda.gov/drug/label.json?search=${URLEncoder.encode(busqueda, "UTF-8")}&limit=1"
        val primero = JSONObject(URL(url).readText()).optJSONArray("results")?.optJSONObject(0)
            ?: return null

        val campos = listOf("indications_and_usage", "purpose", "warnings", "drug_interactions")
        for (campo in campos) {
            val texto = primero.optJSONArray(campo)?.optString(0).orEmpty().trim()
            if (texto.length > 60) return texto.take(800) // Máximo 800 chars para el prompt
        }
        return null
    }

    private fun resumirConClaude(nombreMed: String, textoCrudo: String, condicion: String): String {
        val contexto = if (condicion.isNotBlank())
            "El paciente tiene la siguiente condición de salud: $condicion."
        else ""

        val prompt = """
            Eres un asistente de salud. Tienes el siguiente texto oficial de la FDA sobre el medicamento "$nombreMed":

            ---
            $textoCrudo
            ---

            $contexto

            Resume en UNA SOLA ORACIÓN en español claro y sencillo (máximo 180 caracteres) para qué sirve este medicamento o cuál es su advertencia más importante. No uses jerga médica. No empieces con "Este medicamento". Solo escribe la oración, sin prefijos ni explicaciones extra.
        """.trimIndent()

        val body = JSONObject().apply {
            put("model", "claude-sonnet-4-20250514")
            put("max_tokens", 120)
            put("messages", JSONArray().apply {
                put(JSONObject().apply {
                    put("role", "user")
                    put("content", prompt)
                })
            })
        }.toString()

        val connection = URL("https://api.anthropic.com/v1/messages").openConnection() as java.net.HttpURLConnection
        connection.apply {
            requestMethod = "POST"
            setRequestProperty("Content-Type", "application/json")
            doOutput = true
            outputStream.write(body.toByteArray())
        }

        val respuesta = connection.inputStream.bufferedReader().readText()
        connection.disconnect()

        return JSONObject(respuesta)
            .optJSONArray("content")
            ?.optJSONObject(0)
            ?.optString("text")
            ?.trim()
            ?: "Información disponible, pero no se pudo resumir. Consulta a tu médico."
    }


    private fun usarFallback(queryNorm: String, queryOriginal: String, condicion: String): String {
        val info = infoCurada[queryNorm]
            ?: "No se encontró información para \"$queryOriginal\". Consulta a tu médico."
        return formatearConConsejo(info, queryOriginal, condicion)
    }


    private fun formatearConConsejo(resumen: String, nombreMed: String, condicion: String): String {
        val consejo = consejoExtraPorCondicion(condicion)
        val textoBase = "💊 $nombreMed: $resumen"
        return if (consejo.isBlank()) textoBase else "$textoBase\n\n$consejo"
    }

    private fun consejoExtraPorCondicion(condicion: String): String {
        val c = condicion.lowercase()
        return when {
            c.contains("hipert") ->
                "⚠ Con hipertensión: evita ibuprofeno y naproxeno, ya que pueden elevar la presión. Prefiere paracetamol para el dolor."
            c.contains("diabetes") ->
                "⚠ Con diabetes: algunos jarabes para tos contienen azúcar. Revisa la etiqueta o pide versión sin azúcar."
            c.contains("cardio") ->
                "⚠ Con cardiopatía: no te automediques. Habla con tu cardiólogo antes de agregar cualquier medicamento nuevo."
            c.contains("obes") ->
                "⚠ Con obesidad: algunas dosis se ajustan según el peso. Informa tu peso actual a tu médico."
            else -> ""
        }
    }
}