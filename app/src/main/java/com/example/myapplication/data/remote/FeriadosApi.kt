package com.example.myapplication.data.remote

import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Path

// API pública EXTERNA: feriados de Chile.
// Servicio gratuito y sin clave: https://date.nager.at
// Ejemplo: GET https://date.nager.at/api/v3/PublicHolidays/2026/CL

// Solo usamos 2 campos del JSON (Gson ignora el resto)
data class Feriado(
    val date: String,        // "2026-12-25"
    val localName: String    // "Navidad"
)

interface FeriadosApi {
    @GET("api/v3/PublicHolidays/{anio}/CL")
    suspend fun feriados(@Path("anio") anio: Int): List<Feriado>
}

// Retrofit aparte, porque es otro servidor (no es nuestra API de Spring Boot)
object FeriadosClient {
    val api: FeriadosApi = Retrofit.Builder()
        .baseUrl("https://date.nager.at/")
        .addConverterFactory(GsonConverterFactory.create())
        .build()
        .create(FeriadosApi::class.java)
}
