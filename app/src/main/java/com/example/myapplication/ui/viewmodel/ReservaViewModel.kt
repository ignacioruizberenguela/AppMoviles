package com.example.myapplication.ui.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.myapplication.data.ZarorRepository
import com.example.myapplication.data.remote.FeriadosClient
import com.example.myapplication.model.*
import kotlinx.coroutines.launch

class ReservaViewModel : ViewModel() {

    private val repo = ZarorRepository

    // ---------- Feriados (API externa date.nager.at) ----------
    // "2026-12-25" → "Navidad". Vacío mientras carga o si no hay internet.
    var feriados by mutableStateOf<Map<String, String>>(emptyMap())
        private set

    init {
        cargarFeriados()
    }

    // Trae los feriados de este año y del siguiente
    private fun cargarFeriados() {
        viewModelScope.launch {
            try {
                val anio = repo.fechaHoy().take(4).toInt()
                val lista = FeriadosClient.api.feriados(anio) + FeriadosClient.api.feriados(anio + 1)
                feriados = lista.associate { it.date to it.localName }
            } catch (e: Exception) {
                // Sin internet: el formulario funciona igual, solo que sin el aviso de feriado
            }
        }
    }

    // Nombre del feriado de esa fecha, o null si es un día normal
    fun feriadoEn(fecha: String): String? = feriados[fecha]

    val reservas get() = repo.reservas

    val pendientes: List<Reserva>
        get() = reservas.filter { it.estado == EstadoReserva.PENDIENTE }

    fun reservasDe(usuario: Usuario): List<Reserva> =
        reservas.filter { it.vecinoId == usuario.id }

    // Estados que "ocupan" la sede (rechazadas y canceladas liberan el horario)
    private val estadosActivos = listOf(
        EstadoReserva.PENDIENTE, EstadoReserva.APROBADA, EstadoReserva.PAGADA
    )

    fun estaOcupado(fecha: String, horario: Horario): Boolean =
        reservas.any { it.fecha == fecha && it.horario == horario && it.estado in estadosActivos }

    // Devuelve null si salió bien, o el mensaje de error
    fun enviarSolicitud(usuario: Usuario, fecha: String, horario: Horario, motivo: String): String? {
        if (fecha.isBlank()) return "Elige una fecha"
        if (motivo.isBlank()) return "Escribe el motivo del arriendo"
        if (fecha < repo.fechaHoy()) return "No puedes reservar una fecha pasada"
        if (estaOcupado(fecha, horario)) return "Ese horario ya está tomado para esa fecha"

        repo.guardarReserva(
            Reserva(
                vecinoId = usuario.id,
                vecinoNombre = usuario.nombre,
                fecha = fecha,
                horario = horario,
                motivo = motivo.trim()
            )
        )
        return null
    }

    fun aprobar(reserva: Reserva) = cambiarEstado(reserva, EstadoReserva.APROBADA)
    fun rechazar(reserva: Reserva) = cambiarEstado(reserva, EstadoReserva.RECHAZADA)
    fun cancelar(reserva: Reserva) = cambiarEstado(reserva, EstadoReserva.CANCELADA)

    // adjuntar comprobante
    fun adjuntarComprobante(reserva: Reserva, uri: String) {
        repo.guardarReserva(reserva.copy(comprobanteUri = uri))
    }

    private fun cambiarEstado(reserva: Reserva, estado: EstadoReserva) {
        repo.guardarReserva(reserva.copy(estado = estado))
    }
}