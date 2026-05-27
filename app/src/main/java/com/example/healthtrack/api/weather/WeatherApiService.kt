package com.example.healthtrack.api.weather

import android.os.Handler
import android.os.Looper
import org.json.JSONObject
import java.net.URL
import java.net.URLEncoder
import kotlin.concurrent.thread


class WeatherApiService {


    private val traducciones = mapOf(
        "walking"            to "Caminata",
        "running"            to "Carrera",
        "stretching"         to "Estiramiento",
        "squats"             to "Sentadillas",
        "push ups"           to "Flexiones",
        "plank"              to "Plancha",
        "jumping jacks"      to "Saltos de tijera",
        "cycling"            to "Ciclismo",
        "swimming"           to "Natación",
        "yoga"               to "Yoga",
        "pilates"            to "Pilates",
        "deadlift"           to "Peso muerto",
        "bench press"        to "Press de banca",
        "pull up"            to "Dominadas",
        "lunges"             to "Estocadas",
        "sit ups"            to "Abdominales",
        "mountain climbers"  to "Escaladores",
        "burpees"            to "Burpees",
        "row"                to "Remo",
        "shoulder press"     to "Press de hombros"
    )


    private fun terminosBusquedaPorCondicion(condicion: String): List<String> {
        val c = condicion.lowercase()
        return when {
            c.contains("diabetes")  -> listOf("walking", "stretching", "cycling")
            c.contains("hipert")    -> listOf("walking", "yoga", "stretching")
            c.contains("cardio")    -> listOf("walking", "stretching", "yoga")
            c.contains("obes")      -> listOf("walking", "cycling", "swimming")
            else                    -> listOf("walking", "stretching", "squats")
        }
    }

    fun loadAdvice(
        ciudad: String,
        condicion: String = "",
        onResult: (String) -> Unit
    ) {
        thread {
            val consejo = try {
                val objetivo = ciudad.ifBlank { "Celaya" }
                val encoded = URLEncoder.encode(objetivo, "UTF-8")

                val geoTexto = URL(
                    "https://geocoding-api.open-meteo.com/v1/search?name=$encoded&count=1&language=es&format=json"
                ).readText()
                val primerResultado = JSONObject(geoTexto).optJSONArray("results")?.optJSONObject(0)

                if (primerResultado == null) {
                    consejoSinClima(condicion)
                } else {
                    val lat = primerResultado.getDouble("latitude")
                    val lon = primerResultado.getDouble("longitude")

                    val climaTexto = URL(
                        "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon" +
                                "&current=temperature_2m,precipitation,relative_humidity_2m,weather_code"
                    ).readText()
                    val actual = JSONObject(climaTexto).getJSONObject("current")
                    val temp    = actual.getDouble("temperature_2m").toInt()
                    val lluvia  = actual.optDouble("precipitation", 0.0)
                    val humedad = actual.optInt("relative_humidity_2m", 0)

                    generarConsejoPorClima(objetivo, temp, lluvia, humedad, condicion)
                }
            } catch (_: Exception) {
                consejoSinClima(condicion)
            }
            Handler(Looper.getMainLooper()).post { onResult(consejo) }
        }
    }


    private fun generarConsejoPorClima(
        ciudad: String,
        temp: Int,
        lluvia: Double,
        humedad: Int,
        condicion: String
    ): String {
        val c = condicion.lowercase()
        val calorPercibido = temp >= 28 && humedad >= 70

        return when {
            lluvia > 0.0 -> {
                val extra = when {
                    c.contains("hipert")   -> "Aprovecha para hacer respiración profunda y estiramiento suave adentro."
                    c.contains("diabetes") -> "Haz ejercicio ligero en casa y revisa tu glucosa antes y después."
                    c.contains("cardio")   -> "Evita salir con lluvia fría. Haz movilidad articular en casa."
                    c.contains("obes")     -> "Buen momento para ejercicio en casa: sentadillas suaves o caminata en el patio."
                    else                   -> "Haz estiramientos o caminata corta dentro de casa."
                }
                "🌧 Lluvia en $ciudad ($temp °C, humedad $humedad%). $extra"
            }

            temp >= 35 || calorPercibido -> {
                val extra = when {
                    c.contains("hipert")   -> "Con este calor tu presión puede subir. Descansa en la sombra, toma agua cada 20 min y evita actividad entre 12 y 5 pm."
                    c.contains("diabetes") -> "El calor intenso altera la glucosa. Hidratarte bien es clave; evita esfuerzo físico fuerte al sol."
                    c.contains("cardio")   -> "Con cardiopatía, el calor extremo es riesgo alto. Permanece en un lugar fresco y no hagas esfuerzo."
                    c.contains("obes")     -> "El calor se siente más intenso. Camina solo en la mañana temprano o al anochecer."
                    else                   -> "Toma agua cada 30 minutos y evita el sol entre 12 y 5 pm."
                }
                val intensidad = if (calorPercibido && temp < 35) "calor húmedo intenso" else "mucho calor"
                "🌡 Hay $intensidad en $ciudad ($temp °C, humedad $humedad%). $extra"
            }

            temp in 18..34 -> {
                val extra = when {
                    c.contains("hipert")   -> "Una caminata de 20–30 min a paso moderado ayuda a mantener la presión estable."
                    c.contains("diabetes") -> "Caminar 30 min después de comer ayuda a controlar la glucosa."
                    c.contains("cardio")   -> "Camina a paso ligero; detente si sientes palpitaciones o falta de aire."
                    c.contains("obes")     -> "Clima ideal para caminar 30–40 min. Puedes ir aumentando el ritmo poco a poco."
                    else                   -> "Buen momento para una caminata de 20–30 minutos al aire libre."
                }
                "☀ Clima agradable en $ciudad ($temp °C). $extra"
            }

            else -> consejoFrio(ciudad, temp, condicion)
        }
    }

    private fun consejoFrio(ciudad: String, temp: Int, condicion: String): String {
        val c = condicion.lowercase()
        val extra = when {
            c.contains("cardio")   -> "El frío puede estrechar los vasos sanguíneos. Abrígate bien y calienta 5 min antes de salir."
            c.contains("hipert")   -> "Con frío la presión tiende a subir. Abrígate y no salgas muy temprano."
            c.contains("diabetes") -> "El frío afecta la circulación. Abrígate bien y cuida tus pies al salir."
            c.contains("obes")     -> "Haz ejercicio adentro hoy: caminata en el patio o sentadillas suaves."
            else                   -> "Abrígate bien y haz ejercicio adentro si el frío es muy intenso."
        }
        return "🌬 Hace frío en $ciudad ($temp °C). $extra"
    }

    private fun consejoSinClima(condicion: String): String {
        val c = condicion.lowercase()
        return when {
            c.contains("hipert")   -> "Clima no disponible. Puedes hacer respiración profunda o caminata suave en casa."
            c.contains("diabetes") -> "Clima no disponible. Recuerda caminar 20–30 min al día para ayudar al control de glucosa."
            c.contains("cardio")   -> "Clima no disponible. Haz movilidad articular suave y evita esfuerzos bruscos."
            c.contains("obes")     -> "Clima no disponible. Una caminata de 30 min dentro o fuera de casa es un gran inicio."
            else                   -> "Clima no disponible. Puedes hacer movimiento suave en casa."
        }
    }


    fun loadWorkoutAdvice(
        query: String,
        condicion: String = "",
        onResult: (String) -> Unit
    ) {
        thread {
            val consejo = try {
                val terminos = if (condicion.isNotBlank()) {
                    terminosBusquedaPorCondicion(condicion)
                } else {
                    listOf(query.ifBlank { "walking" })
                }

                val ejerciciosEncontrados = mutableListOf<String>()

                for (termino in terminos.take(2)) {
                    if (ejerciciosEncontrados.size >= 3) break
                    val encoded = URLEncoder.encode(termino, "UTF-8")
                    val texto = URL(
                        "https://wger.de/api/v2/exercise/search/?term=$encoded&language=english&format=json"
                    ).readText()
                    val sugerencias = JSONObject(texto).optJSONArray("suggestions")

                    if (sugerencias != null) {
                        for (i in 0 until minOf(2, sugerencias.length())) {
                            val valor = sugerencias.getJSONObject(i).optString("value")
                                .lowercase().trim()
                            if (valor.isNotBlank()) {
                                val traducido = traducciones.entries
                                    .firstOrNull { valor.contains(it.key) }?.value
                                    ?: valor.replaceFirstChar { it.uppercase() }
                                if (!ejerciciosEncontrados.contains(traducido)) {
                                    ejerciciosEncontrados.add(traducido)
                                }
                            }
                        }
                    }
                }

                if (ejerciciosEncontrados.isEmpty()) {
                    consejoEjercicioPorCondicion(condicion)
                } else {
                    val intro = introEjercicioPorCondicion(condicion)
                    "$intro ${ejerciciosEncontrados.take(3).joinToString(", ")}."
                }
            } catch (_: Exception) {
                consejoEjercicioPorCondicion(condicion)
            }
            Handler(Looper.getMainLooper()).post { onResult(consejo) }
        }
    }

    private fun introEjercicioPorCondicion(condicion: String): String {
        val c = condicion.lowercase()
        return when {
            c.contains("diabetes") -> "Para ayudar al control de glucosa, te sugerimos:"
            c.contains("hipert")   -> "Ejercicios de bajo impacto recomendados para ti:"
            c.contains("cardio")   -> "Actividad suave apropiada para tu condición:"
            c.contains("obes")     -> "Para empezar a moverte de forma segura, prueba:"
            else                   -> "Ejercicios sugeridos para hoy:"
        }
    }

    private fun consejoEjercicioPorCondicion(condicion: String): String {
        val c = condicion.lowercase()
        return when {
            c.contains("diabetes") ->
                "Para el control de glucosa: caminata 30 min después de comer, estiramientos de piernas y bicicleta estacionaria a ritmo suave."
            c.contains("hipert") ->
                "Para la presión: caminata suave 20–30 min, respiración diafragmática y estiramiento de cuello y hombros."
            c.contains("cardio") ->
                "Para el corazón: caminata ligera 15–20 min, yoga suave o tai-chi. Detente si sientes malestar."
            c.contains("obes") ->
                "Para empezar: caminata 20–30 min, ejercicios en silla (elevación de piernas, giros de torso) y natación si es posible."
            else ->
                "Ejercicios sugeridos: caminata ligera 20–30 min, estiramientos en silla y movilidad suave de articulaciones."
        }
    }
}