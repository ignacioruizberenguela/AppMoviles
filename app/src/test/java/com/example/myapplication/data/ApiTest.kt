package com.example.myapplication.data

import com.example.myapplication.data.remote.ApiClient
import com.example.myapplication.data.remote.MovimientoResponse
import com.example.myapplication.data.remote.ReservaResponse
import com.example.myapplication.data.remote.UsuarioResponse
import com.example.myapplication.data.remote.aRequest
import com.example.myapplication.model.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException

// Pruebas de la conexión con la API de Spring Boot (sin red: solo conversión de datos y errores)
class ApiTest {

    // ---------- JSON de la API → modelos de la app ----------
    @Test
    fun reservaResponse_seConvierteEnReserva() {
        val respuesta = ReservaResponse(
            33, 2, "María González", "2026-12-04", Horario.MANANA, "Cumpleaños", EstadoReserva.PENDIENTE, null
        )
        val reserva = respuesta.aModelo()

        assertEquals(33, reserva.id)
        assertEquals(2, reserva.vecinoId)
        assertEquals("2026-12-04", reserva.fecha)
        assertEquals(Horario.MANANA, reserva.horario)
        assertEquals(EstadoReserva.PENDIENTE, reserva.estado)
    }

    @Test
    fun usuarioResponse_guardaLaPasswordQueEscribioElUsuario() {
        // La API nunca manda la contraseña; la app guarda la escrita para entrar sin conexión
        val usuario = UsuarioResponse(2, "María González", "12345678-5", "maria@correo.cl", Rol.VECINO)
            .aModelo(password = "1234")

        assertEquals("1234", usuario.password)
        assertEquals(Rol.VECINO, usuario.rol)
    }

    @Test
    fun movimientoResponse_mantieneLaReservaEnlazada() {
        val movimiento = MovimientoResponse(
            5, TipoMovimiento.INGRESO, Categoria.ARRIENDO, 25000, "2026-12-03", "Arriendo", 33, null
        ).aModelo()

        assertEquals(33, movimiento.reservaId)
        assertEquals(25000, movimiento.monto)
    }

    // ---------- Modelos de la app → JSON para la API ----------
    @Test
    fun movimientoSinFecha_seEnviaConFechaNull() {
        // Si la fecha viene vacía, la API usa la de hoy
        val movimiento = Movimiento(
            tipo = TipoMovimiento.EGRESO, categoria = Categoria.LUZ, monto = 18500,
            fecha = "", descripcion = "Cuenta de luz"
        )
        assertNull(movimiento.aRequest().fecha)
    }

    @Test
    fun usuarioSinPassword_noCambiaLaPasswordEnLaApi() {
        val usuario = Usuario(4, "Ana Rojas", "14.444.444-4", "tesoreria@zaror.cl", Rol.TESORERIA, "")
        assertNull(usuario.aRequest().password)
    }

    // ---------- Mensajes de error ----------
    @Test
    fun errorDeLaApi_muestraElMensajeDelServidor() {
        val error = errorHttp(409, """{"error":"Ese horario ya está reservado"}""")
        assertEquals("Ese horario ya está reservado", ApiClient.mensajeDeError(error))
    }

    @Test
    fun errorDeValidacion_muestraElMensajeDelCampo() {
        val error = errorHttp(400, """{"error":"Datos inválidos","campos":{"monto":"El monto debe ser mayor a 0"}}""")
        assertEquals("El monto debe ser mayor a 0", ApiClient.mensajeDeError(error))
    }

    @Test
    fun errorSinCuerpo_muestraElCodigo() {
        assertEquals("Error del servidor (500)", ApiClient.mensajeDeError(errorHttp(500, "")))
    }

    @Test
    fun sinInternet_muestraSinConexion() {
        assertEquals("Sin conexión con el servidor", ApiClient.mensajeDeError(IOException("timeout")))
    }

    // Crea un error HTTP como los que lanza Retrofit
    private fun errorHttp(codigo: Int, cuerpo: String) = HttpException(
        Response.error<Any>(codigo, cuerpo.toResponseBody("application/json".toMediaType()))
    )
}
