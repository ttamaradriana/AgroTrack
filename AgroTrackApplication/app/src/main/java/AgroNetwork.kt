package com.example.agrotrackapplication

import android.content.Context
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Query
data class IdRefDto(
    val id: Long
)

data class LoteDto(
    val id: Long? = null,
    val usuario: IdRefDto? = null,
    val especie: IdRefDto? = null,
    val nombreLote: String,
    val cantidadAnimales: Int,
    val ubicacion: String? = null,
    val fechaAlta: String? = null,
    val estado: String = "ACTIVO"
)

data class LoginRequest(
    val email: String,
    val password: String
)

data class UsuarioDto(
    val id: Long? = null,
    val nombre: String,
    val email: String,
    val passwordHash: String? = null,
    val rol: String? = "USER"
)

interface AgroApiService {
    @GET("api/lotes")
    suspend fun obtenerLotes(@Query("usuarioId") usuarioId: Long): List<LoteDto>

    @POST("api/lotes")
    suspend fun crearLote(@Body lote: LoteDto): Response<LoteDto>

    @POST("api/usuarios")
    suspend fun registrarUsuario(@Body usuario: UsuarioDto): Response<UsuarioDto>

    @POST("api/usuarios/login")
    suspend fun loginUsuario(@Body credenciales: LoginRequest): Response<UsuarioDto>
}

object AgroRetrofitClient {
    private const val PREFS_NAME = "agrotrack_prefs"
    private const val KEY_BASE_URL = "backend_base_url"
    const val DEFAULT_BASE_URL = "http://192.168.1.90:8080/"

    @Volatile
    private var currentBaseUrl: String = DEFAULT_BASE_URL

    @Volatile
    private var apiInstance: AgroApiService? = null

    fun init(context: Context) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        currentBaseUrl = normalizarUrl(
            prefs.getString(KEY_BASE_URL, DEFAULT_BASE_URL) ?: DEFAULT_BASE_URL
        )
        apiInstance = buildApi(currentBaseUrl)
    }

    fun getBaseUrl(context: Context? = null): String {
        if (context != null) {
            val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            return normalizarUrl(prefs.getString(KEY_BASE_URL, currentBaseUrl) ?: currentBaseUrl)
        }
        return currentBaseUrl
    }

    fun actualizarBaseUrl(context: Context, nuevaUrlOIp: String) {
        val normalizada = normalizarUrl(nuevaUrlOIp)
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_BASE_URL, normalizada)
            .apply()
        currentBaseUrl = normalizada
        apiInstance = buildApi(normalizada)
    }

    val api: AgroApiService
        get() = apiInstance ?: synchronized(this) {
            apiInstance ?: buildApi(currentBaseUrl).also { apiInstance = it }
        }

    private fun buildApi(baseUrl: String): AgroApiService {
        return Retrofit.Builder()
            .baseUrl(normalizarUrl(baseUrl))
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(AgroApiService::class.java)
    }

    private fun normalizarUrl(raw: String): String {
        val limpio = raw.trim()
        if (limpio.isEmpty()) return DEFAULT_BASE_URL
        val conEsquema = if (limpio.startsWith("http://") || limpio.startsWith("https://")) {
            limpio
        } else {
            "http://$limpio"
        }
        return if (conEsquema.endsWith("/")) conEsquema else "$conEsquema/"
    }
}