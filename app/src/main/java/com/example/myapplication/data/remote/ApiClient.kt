package com.example.myapplication.data.remote

import com.google.gson.Gson
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.io.IOException
import java.util.concurrent.TimeUnit

// Crea Retrofit una sola vez para toda la app.
object ApiClient {

    // 10.0.2.2 = el "localhost" de tu PC visto desde el emulador.
    // (Con un celular real habría que poner la IP del PC en la red, ej: http://192.168.1.10:8080/)
    private const val BASE_URL = "http://10.0.2.2:8080/"

    // Id del usuario con sesión. Se envía en cada petición como X-Usuario-Id.
    @Volatile
    var usuarioId: Int? = null

    private val cliente = OkHttpClient.Builder()
        // Agrega el encabezado de sesión a todas las peticiones
        .addInterceptor { chain ->
            val pedido = chain.request().newBuilder()
            usuarioId?.let { pedido.header("X-Usuario-Id", it.toString()) }
            chain.proceed(pedido.build())
        }
        // Muestra cada petición y respuesta en Logcat (etiqueta "okhttp")
        .addInterceptor(HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BODY })
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    val api: ZarorApi = Retrofit.Builder()
        .baseUrl(BASE_URL)
        .client(cliente)
        .addConverterFactory(GsonConverterFactory.create())
        .build()
        .create(ZarorApi::class.java)

    // Convierte cualquier error en un mensaje entendible para el usuario
    fun mensajeDeError(e: Throwable): String = when (e) {
        is HttpException -> leerErrorApi(e) ?: "Error del servidor (${e.code()})"
        is IOException -> "Sin conexión con el servidor"
        else -> e.message ?: "Error inesperado"
    }

    // Lee el JSON { "error": "...", "campos": {...} } que devuelve Spring Boot
    private fun leerErrorApi(e: HttpException): String? = try {
        val cuerpo = e.response()?.errorBody()?.string()
        val error = Gson().fromJson(cuerpo, ErrorResponse::class.java)
        val detalle = error?.campos?.values?.firstOrNull()
        detalle ?: error?.error
    } catch (_: Exception) {
        null
    }
}
