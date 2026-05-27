package com.example.healthtrack.ui.home

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.example.healthtrack.data.preferences.AppPreferences
import com.example.healthtrack.data.repository.HealthRepository
import com.example.healthtrack.ui.detail.HistorialActivity
import com.example.healthtrack.api.openfda.OpenFdaApiService
import com.example.healthtrack.ui.auth.PerfilActivity
import com.example.healthtrack.ui.metrics.RegistrarMetricasActivity
import com.example.healthtrack.api.weather.WeatherApiService
import com.example.healthtrack.databinding.ActivityHomeBinding
import com.google.firebase.auth.FirebaseAuth

class HomeActivity : AppCompatActivity() {

    private lateinit var binding: ActivityHomeBinding
    private lateinit var auth: FirebaseAuth
    private val repo = HealthRepository()
    private val weatherApi = WeatherApiService()
    private val fdaApi = OpenFdaApiService()

    override fun onCreate(savedInstanceState: Bundle?) {
        AppPreferences.apply(this)
        super.onCreate(savedInstanceState)
        binding = ActivityHomeBinding.inflate(layoutInflater)
        setContentView(binding.root)

        auth = FirebaseAuth.getInstance()

        cargarPerfil()
        cargarMetricas()

        binding.btnNavHome.setOnClickListener {
        }
        binding.btnNavRegistrar.setOnClickListener {
            startActivity(Intent(this, RegistrarMetricasActivity::class.java))
        }
        binding.btnNavHistorial.setOnClickListener {
            startActivity(Intent(this, HistorialActivity::class.java))
        }
        binding.btnNavPerfil.setOnClickListener {
            startActivity(Intent(this, PerfilActivity::class.java))
        }
    }

    override fun onResume() {
        super.onResume()
        cargarPerfil()
        cargarMetricas()
    }

    private fun cargarPerfil() {
        val email = auth.currentUser?.email ?: "Usuario"
        repo.loadProfile({ perfil ->
            val nombre = perfil?.nombre?.ifBlank { email } ?: email
            binding.tvSaludo.text = "Buenas tardes\n$nombre"
            binding.tvAvatar.text = perfil?.initials()
                ?: email.substringBefore("@").take(2).uppercase()

            val ciudad = perfil?.ciudad.orEmpty()
            val condicion = perfil?.condicion.orEmpty()

            weatherApi.loadAdvice(ciudad, condicion) { consejo ->
                binding.tvWeatherAdvice.text = consejo
            }

            weatherApi.loadWorkoutAdvice("caminata", condicion) { consejo ->
                binding.tvWorkoutAdvice.text = consejo
            }

            val medicamentoPrincipal = medicamentoPorCondicion(condicion)
            fdaApi.searchDrug(medicamentoPrincipal, condicion) { info ->
                binding.tvFdaAdvice.text = info
            }

        }, {
            binding.tvSaludo.text = "Buenas tardes\n$email"
            binding.tvAvatar.text = email.substringBefore("@").take(2).uppercase()
        })
    }

    private fun cargarMetricas() {
        repo.loadLatestMetrics({ metricas ->
            val ultimaPresion = metricas.firstOrNull {
                it.presionSistolica != null && it.presionDiastolica != null
            }
            val ultimaGlucosa = metricas.firstOrNull { it.glucosa != null }
            val ultimoCorazon = metricas.firstOrNull { it.frecuenciaCardiaca != null }
            val ultimoPeso = metricas.firstOrNull { it.peso != null }
            val ultimaRecomendacion = metricas.firstOrNull { it.recomendacion.isNotBlank() }

            binding.tvPresionValor.text =
                if (ultimaPresion == null) "--/--"
                else "${ultimaPresion.presionSistolica}/${ultimaPresion.presionDiastolica}"

            binding.tvGlucosaValor.text = ultimaGlucosa?.glucosa?.toString() ?: "--"
            binding.tvFrecuenciaValor.text = ultimoCorazon?.frecuenciaCardiaca?.toString() ?: "--"
            binding.tvPesoValor.text = ultimoPeso?.peso?.toString() ?: "--"

            binding.tvStatus.text =
                if (metricas.any { it.nivelAlerta == "atencion" || it.nivelAlerta == "cuidado" })
                    "Revisar"
                else
                    "Estable"

            binding.tvRecommendation.text = ultimaRecomendacion?.recomendacion
                ?: "Registra tus métricas para mantener actualizado tu historial."

        }, {
            binding.tvRecommendation.text = "No se pudieron cargar las métricas."
        })
    }

    private fun medicamentoPorCondicion(condicion: String): String = when {
        condicion.lowercase().contains("diabetes")   -> "metformina"
        condicion.lowercase().contains("hipert")     -> "losartan"
        condicion.lowercase().contains("cardio")     -> "atorvastatina"
        condicion.lowercase().contains("obes")       -> "metformina"
        else                                          -> "paracetamol"
    }
}