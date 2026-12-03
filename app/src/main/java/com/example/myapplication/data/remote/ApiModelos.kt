package com.example.myapplication.data.remote

import com.example.myapplication.model.*

// DTOs: la forma exacta del JSON que viaja entre la app y la API de Spring Boot.
// Las fechas viajan como texto "2026-12-03" (igual que en la app).

// ---------- Lo que la app ENVÍA ----------
data class LoginRequest(val email: String, val password: String)

data class RegistroRequest(
    val nombre: String,
    val rut: String,
    val email: String,
    val password: String
)

data class UsuarioRequest(
    val nombre: String,
    val rut: String,
    val email: String,
    val rol: Rol,
    val password: String?          // al editar, null = mantener la actual
)

data class ReservaRequest(val fecha: String, val horario: Horario, val motivo: String)

data class EstadoRequest(val estado: EstadoReserva)

data class ComprobanteRequest(val comprobanteUri: String)

data class MovimientoRequest(
    val tipo: TipoMovimiento,
    val categoria: Categoria,
    val monto: Int,
    val fecha: String?,
    val descripcion: String,
    val reservaId: Int?,
    val comprobanteUri: String?
)

// ---------- Lo que la app RECIBE ----------
data class UsuarioResponse(
    val id: Int,
    val nombre: String,
    val rut: String,
    val email: String,
    val rol: Rol
) {
    // La API nunca devuelve la contraseña; guardamos la que escribió el usuario
    // para poder entrar sin conexión.
    fun aModelo(password: String = "") = Usuario(id, nombre, rut, email, rol, password)
}

data class ReservaResponse(
    val id: Int,
    val vecinoId: Int,
    val vecinoNombre: String,
    val fecha: String,
    val horario: Horario,
    val motivo: String,
    val estado: EstadoReserva,
    val comprobanteUri: String?
) {
    fun aModelo() = Reserva(id, vecinoId, vecinoNombre, fecha, horario, motivo, estado, comprobanteUri)
}

data class MovimientoResponse(
    val id: Int,
    val tipo: TipoMovimiento,
    val categoria: Categoria,
    val monto: Int,
    val fecha: String,
    val descripcion: String,
    val reservaId: Int?,
    val comprobanteUri: String?
) {
    fun aModelo() = Movimiento(id, tipo, categoria, monto, fecha, descripcion, reservaId, comprobanteUri)
}

// Errores de la API: { "error": "...", "campos": { "monto": "..." } }
data class ErrorResponse(
    val error: String?,
    val campos: Map<String, String>?
)

// ---------- Conversión modelo → request ----------
fun Usuario.aRequest() = UsuarioRequest(nombre, rut, email, rol, password.ifBlank { null })

fun Movimiento.aRequest() = MovimientoRequest(
    tipo, categoria, monto, fecha.ifBlank { null }, descripcion, reservaId, comprobanteUri
)
