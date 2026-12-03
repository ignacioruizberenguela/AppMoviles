package com.example.myapplication.data.remote

import retrofit2.http.*

// Endpoints de la API de Spring Boot (repo appmoviles-springbootapi).
// Retrofit genera el código de cada llamada a partir de estas anotaciones.
// El encabezado X-Usuario-Id lo agrega ApiClient automáticamente.
interface ZarorApi {

    // ---------- Auth ----------
    @POST("api/auth/login")
    suspend fun login(@Body body: LoginRequest): UsuarioResponse

    @POST("api/auth/registro")
    suspend fun registro(@Body body: RegistroRequest): UsuarioResponse

    // ---------- Usuarios (solo Admin) ----------
    @GET("api/usuarios")
    suspend fun usuarios(): List<UsuarioResponse>

    @POST("api/usuarios")
    suspend fun crearUsuario(@Body body: UsuarioRequest): UsuarioResponse

    @PUT("api/usuarios/{id}")
    suspend fun editarUsuario(@Path("id") id: Int, @Body body: UsuarioRequest): UsuarioResponse

    @DELETE("api/usuarios/{id}")
    suspend fun eliminarUsuario(@Path("id") id: Int)

    // ---------- Reservas ----------
    @GET("api/reservas")
    suspend fun reservas(): List<ReservaResponse>

    @POST("api/reservas")
    suspend fun crearReserva(@Body body: ReservaRequest): ReservaResponse

    @PATCH("api/reservas/{id}/estado")
    suspend fun cambiarEstado(@Path("id") id: Int, @Body body: EstadoRequest): ReservaResponse

    @PATCH("api/reservas/{id}/comprobante")
    suspend fun adjuntarComprobante(@Path("id") id: Int, @Body body: ComprobanteRequest): ReservaResponse

    @DELETE("api/reservas/{id}")
    suspend fun eliminarReserva(@Path("id") id: Int)

    // ---------- Movimientos ----------
    @GET("api/movimientos")
    suspend fun movimientos(): List<MovimientoResponse>

    @POST("api/movimientos")
    suspend fun crearMovimiento(@Body body: MovimientoRequest): MovimientoResponse

    @PUT("api/movimientos/{id}")
    suspend fun editarMovimiento(@Path("id") id: Int, @Body body: MovimientoRequest): MovimientoResponse

    @DELETE("api/movimientos/{id}")
    suspend fun eliminarMovimiento(@Path("id") id: Int)
}
