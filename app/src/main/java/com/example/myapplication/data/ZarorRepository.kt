package com.example.myapplication.data

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.room.withTransaction
import com.example.myapplication.data.remote.*
import com.example.myapplication.model.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// Resultado de una llamada a la API que la pantalla necesita esperar (login, registro)
sealed interface Resultado<out T> {
    data class Ok<T>(val dato: T) : Resultado<T>
    data class Error(val mensaje: String) : Resultado<Nothing>
    data object SinConexion : Resultado<Nothing>
}

// Fuente de datos única de la app.
// - Las listas son lo que ve la UI.
// - Room guarda una copia en el celular (sirve sin conexión).
// - La API de Spring Boot es la fuente oficial: cada cambio se envía allá
//   y al sincronizar, lo de la API reemplaza lo local.
object ZarorRepository {

    // Lo que observan las pantallas (empiezan vacías y se llenan desde Room / API)
    val usuarios = mutableStateListOf<Usuario>()
    val reservas = mutableStateListOf<Reserva>()
    val movimientos = mutableStateListOf<Movimiento>()

    private lateinit var db: AppDatabase
    private lateinit var sesion: SesionDataStore
    private val api = ApiClient.api

    // true cuando ya se cargo la data desde Room y DataStore
    var cargado by mutableStateOf(false)
        private set

    // Usuario cuya sesión quedó guardada (null = nadie)
    var usuarioGuardado by mutableStateOf<Usuario?>(null)
        private set

    // Mensajes para el Snackbar (errores de la API, sin conexión...). ZarorApp los escucha.
    // Un Channel guarda los mensajes hasta que alguien los lea (no se pierden).
    private val _mensajes = Channel<String>(Channel.BUFFERED)
    val mensajes: Flow<String> = _mensajes.receiveAsFlow()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)  // trabajo en segundo plano

    // ---------- Datos de prueba (solo la primera vez, para usar la app sin backend) ----------
    private val usuariosIniciales = listOf(
        Usuario(1, "Admin Zaror", "11.111.111-1", "admin@zaror.cl", Rol.ADMIN, "1234"),
        Usuario(2, "María González", "12.222.222-2", "maria@correo.cl", Rol.VECINO, "1234"),
        Usuario(3, "Carlos Soto", "13.333.333-3", "carlos@correo.cl", Rol.VECINO, "1234"),
        Usuario(4, "Ana Rojas", "14.444.444-4", "tesoreria@zaror.cl", Rol.TESORERIA, "1234"),
        Usuario(5, "Pedro Muñoz", "15.555.555-5", "secretaria@zaror.cl", Rol.SECRETARIA, "1234"),
        Usuario(6, "Rosa Díaz", "16.666.666-6", "directiva@zaror.cl", Rol.DIRECTIVA, "1234")
    )

    private val reservasIniciales = listOf(
        Reserva(1, 2, "María González", "2026-11-15", Horario.TARDE, "Cumpleaños familiar"),
        Reserva(2, 3, "Carlos Soto", "2026-11-22", Horario.MANANA, "Reunión de comité")
    )

    private val movimientosIniciales = listOf(
        Movimiento(1, TipoMovimiento.INGRESO, Categoria.ARRIENDO, 25000, "2026-11-02", "Arriendo sede - cumpleaños"),
        Movimiento(2, TipoMovimiento.EGRESO, Categoria.LUZ, 18500, "2026-11-05", "Cuenta de luz octubre")
    )

    // ---------- Arranque: se llama una vez desde MainActivity ----------
    fun iniciar(context: Context) {
        if (::db.isInitialized) return   // ya estaba iniciado
        db = AppDatabase.getDatabase(context)
        sesion = SesionDataStore(context)

        scope.launch {
            // Primera vez: la base está vacía → cargamos los datos de prueba
            if (db.usuarioDao().contar() == 0) {
                db.usuarioDao().guardarTodos(usuariosIniciales)
                db.reservaDao().guardarTodas(reservasIniciales)
                db.movimientoDao().guardarTodos(movimientosIniciales)
            }

            // Leemos desde Room...
            val u = db.usuarioDao().todos()
            val r = db.reservaDao().todas()
            val m = db.movimientoDao().todos()

            // ...y desde DataStore, quién tenía la sesión abierta
            val idSesion = sesion.leerUsuarioId()

            // Llenamos en el hilo principal (el de la UI)
            withContext(Dispatchers.Main) {
                usuarios.clear(); usuarios.addAll(u)
                reservas.clear(); reservas.addAll(r)
                movimientos.clear(); movimientos.addAll(m)
                usuarioGuardado = u.find { it.id == idSesion }
                cargado = true
            }

            // Si había sesión, traemos lo último desde la API
            usuarioGuardado?.let {
                ApiClient.usuarioId = it.id
                sincronizar()
            }
        }
    }

    // =====================================================
    // SINCRONIZAR: API → Room → pantallas
    // =====================================================
    // Devuelve true si pudo hablar con la API
    suspend fun sincronizar(): Boolean {
        val usuario = usuarioGuardado ?: return false
        return try {
            val r = api.reservas().map { it.aModelo() }
            val m = api.movimientos().map { it.aModelo() }
            // La lista de usuarios solo la puede pedir el Admin
            val u = if (usuario.rol == Rol.ADMIN) {
                api.usuarios().map { remoto -> remoto.aModelo(passwordLocal(remoto.id)) }
            } else null

            // Guardamos en Room (copia sin conexión)
            db.withTransaction {
                db.reservaDao().borrarTodas(); db.reservaDao().guardarTodas(r)
                db.movimientoDao().borrarTodos(); db.movimientoDao().guardarTodos(m)
                if (u != null) { db.usuarioDao().borrarTodos(); db.usuarioDao().guardarTodos(u) }
            }

            // Actualizamos lo que ven las pantallas
            withContext(Dispatchers.Main) {
                reservas.clear(); reservas.addAll(r)
                movimientos.clear(); movimientos.addAll(m)
                if (u != null) { usuarios.clear(); usuarios.addAll(u) }
            }
            true
        } catch (e: Exception) {
            avisar(
                if (e is IOException) "Sin conexión con el servidor: mostrando datos guardados en el celular"
                else ApiClient.mensajeDeError(e)
            )
            false
        }
    }

    // Para el botón "Actualizar" del header
    fun sincronizarAhora() {
        scope.launch { if (sincronizar()) avisar("Datos actualizados") }
    }

    // =====================================================
    // LOGIN y REGISTRO (la pantalla espera la respuesta)
    // =====================================================
    suspend fun login(email: String, password: String): Resultado<Usuario> = try {
        val usuario = api.login(LoginRequest(email, password)).aModelo(password)
        guardarUsuarioLocal(usuario)
        Resultado.Ok(usuario)
    } catch (e: IOException) {
        Resultado.SinConexion
    } catch (e: Exception) {
        Resultado.Error(ApiClient.mensajeDeError(e))
    }

    suspend fun registrar(nombre: String, rut: String, email: String, password: String): Resultado<Usuario> = try {
        val usuario = api.registro(RegistroRequest(nombre, rut, email, password)).aModelo(password)
        guardarUsuarioLocal(usuario)
        Resultado.Ok(usuario)
    } catch (e: IOException) {
        Resultado.SinConexion
    } catch (e: Exception) {
        Resultado.Error(ApiClient.mensajeDeError(e))
    }

    // ---------- USUARIOS (CRUD del Admin) ----------
    // id = 0 → crear; id distinto de 0 → editar
    fun guardarUsuario(usuario: Usuario) {
        val anterior = usuarios.find { it.id == usuario.id }   // null = es nuevo
        val final = if (usuario.id == 0) usuario.copy(id = siguienteId(usuarios.map { it.id })) else usuario
        ponerUsuario(final)
        enSegundoPlano { db.usuarioDao().guardar(final) }

        enApi(alFallar = { if (anterior == null) quitarUsuario(final.id) else guardarUsuarioLocal(anterior) }) {
            if (anterior == null) {
                val creado = api.crearUsuario(final.aRequest()).aModelo(final.password)
                quitarUsuario(final.id)        // sale el id temporal...
                guardarUsuarioLocal(creado)    // ...entra el id real de la API
            } else {
                guardarUsuarioLocal(api.editarUsuario(final.id, final.aRequest()).aModelo(final.password))
            }
        }
    }

    fun eliminarUsuario(id: Int) {
        val anterior = usuarios.find { it.id == id } ?: return
        usuarios.removeAll { it.id == id }
        enSegundoPlano { db.usuarioDao().eliminar(id) }
        enApi(alFallar = { guardarUsuarioLocal(anterior) }) { api.eliminarUsuario(id) }
    }

    // ---------- RESERVAS ----------
    fun guardarReserva(reserva: Reserva) {
        val anterior = reservas.find { it.id == reserva.id }   // null = es nueva
        val final = if (reserva.id == 0) reserva.copy(id = siguienteId(reservas.map { it.id })) else reserva
        ponerReserva(final)
        enSegundoPlano { db.reservaDao().guardar(final) }

        enApi(alFallar = { if (anterior == null) quitarReserva(final.id) else guardarReservaLocal(anterior) }) {
            when {
                // Nueva solicitud del vecino
                anterior == null -> {
                    val creada = api.crearReserva(ReservaRequest(final.fecha, final.horario, final.motivo)).aModelo()
                    quitarReserva(final.id)
                    guardarReservaLocal(creada)
                }
                // Aprobar / rechazar / cancelar.
                // PAGADA no se envía: la API la marca sola cuando Tesorería registra el ingreso.
                anterior.estado != final.estado && final.estado != EstadoReserva.PAGADA ->
                    guardarReservaLocal(api.cambiarEstado(final.id, EstadoRequest(final.estado)).aModelo())

                // Comprobante de pago
                final.comprobanteUri != null && final.comprobanteUri != anterior.comprobanteUri ->
                    guardarReservaLocal(
                        api.adjuntarComprobante(final.id, ComprobanteRequest(final.comprobanteUri)).aModelo()
                    )
            }
        }
    }

    fun eliminarReserva(id: Int) {
        val anterior = reservas.find { it.id == id } ?: return
        reservas.removeAll { it.id == id }
        enSegundoPlano { db.reservaDao().eliminar(id) }
        enApi(alFallar = { guardarReservaLocal(anterior) }) { api.eliminarReserva(id) }
    }

    // ---------- MOVIMIENTOS ----------
    fun guardarMovimiento(movimiento: Movimiento) {
        val anterior = movimientos.find { it.id == movimiento.id }   // null = es nuevo
        val final = if (movimiento.id == 0) {
            movimiento.copy(
                id = siguienteId(movimientos.map { it.id }),
                fecha = movimiento.fecha.ifBlank { fechaHoy() }
            )
        } else movimiento

        ponerMovimiento(final)
        enSegundoPlano { db.movimientoDao().guardar(final) }

        enApi(alFallar = { if (anterior == null) quitarMovimiento(final.id) else guardarMovimientoLocal(anterior) }) {
            if (anterior == null) {
                val creado = api.crearMovimiento(final.aRequest()).aModelo()
                quitarMovimiento(final.id)
                guardarMovimientoLocal(creado)
            } else {
                guardarMovimientoLocal(api.editarMovimiento(final.id, final.aRequest()).aModelo())
            }
        }
    }

    fun eliminarMovimiento(id: Int) {
        val anterior = movimientos.find { it.id == id } ?: return
        movimientos.removeAll { it.id == id }
        enSegundoPlano { db.movimientoDao().eliminar(id) }
        enApi(alFallar = { guardarMovimientoLocal(anterior) }) { api.eliminarMovimiento(id) }
    }

    // ---------- SESIÓN (DataStore) ----------
    fun guardarSesion(usuario: Usuario) {
        usuarioGuardado = usuario
        ApiClient.usuarioId = usuario.id      // desde ahora, cada petición lleva X-Usuario-Id
        scope.launch {
            sesion.guardar(usuario.id)
            sincronizar()                     // trae los datos de este usuario
        }
    }

    fun borrarSesion() {
        usuarioGuardado = null
        ApiClient.usuarioId = null
        enSegundoPlano { sesion.borrar() }
    }

    // =====================================================
    // Utilidades internas
    // =====================================================

    // Llama a la API en segundo plano.
    // - Sin conexión: el cambio queda solo en el celular y se avisa.
    // - La API lo rechaza (ej: horario ocupado, sin permiso): se deshace el cambio local y se avisa.
    private fun enApi(alFallar: suspend () -> Unit = {}, llamada: suspend () -> Unit) {
        if (!::db.isInitialized) return
        scope.launch {
            try {
                llamada()
            } catch (e: IOException) {
                avisar("Sin conexión: el cambio quedó guardado solo en este celular")
            } catch (e: Exception) {
                alFallar()
                avisar(ApiClient.mensajeDeError(e))
            }
        }
    }

    // Ejecuta una operación de Room sin congelar la pantalla
    private fun enSegundoPlano(accion: suspend () -> Unit) {
        if (::db.isInitialized) scope.launch { accion() }
    }

    private fun avisar(mensaje: String) {
        _mensajes.trySend(mensaje)
    }

    // --- Cambios en las listas (siempre en el hilo principal) ---
    private fun ponerUsuario(u: Usuario) {
        val i = usuarios.indexOfFirst { it.id == u.id }
        if (i == -1) usuarios.add(u) else usuarios[i] = u
    }

    private fun ponerReserva(r: Reserva) {
        val i = reservas.indexOfFirst { it.id == r.id }
        if (i == -1) reservas.add(r) else reservas[i] = r
    }

    private fun ponerMovimiento(m: Movimiento) {
        val i = movimientos.indexOfFirst { it.id == m.id }
        if (i == -1) movimientos.add(0, m) else movimientos[i] = m   // nuevos arriba
    }

    // --- Lista + Room juntos (se usan desde segundo plano) ---
    private suspend fun guardarUsuarioLocal(u: Usuario) {
        withContext(Dispatchers.Main) { ponerUsuario(u) }
        db.usuarioDao().guardar(u)
    }

    private suspend fun guardarReservaLocal(r: Reserva) {
        withContext(Dispatchers.Main) { ponerReserva(r) }
        db.reservaDao().guardar(r)
    }

    private suspend fun guardarMovimientoLocal(m: Movimiento) {
        withContext(Dispatchers.Main) { ponerMovimiento(m) }
        db.movimientoDao().guardar(m)
    }

    private suspend fun quitarUsuario(id: Int) {
        withContext(Dispatchers.Main) { usuarios.removeAll { it.id == id } }
        db.usuarioDao().eliminar(id)
    }

    private suspend fun quitarReserva(id: Int) {
        withContext(Dispatchers.Main) { reservas.removeAll { it.id == id } }
        db.reservaDao().eliminar(id)
    }

    private suspend fun quitarMovimiento(id: Int) {
        withContext(Dispatchers.Main) { movimientos.removeAll { it.id == id } }
        db.movimientoDao().eliminar(id)
    }

    // La API no devuelve contraseñas: conservamos la que había en el celular
    private fun passwordLocal(id: Int): String = usuarios.find { it.id == id }?.password ?: ""

    private fun siguienteId(ids: List<Int>): Int = (ids.maxOrNull() ?: 0) + 1

    fun fechaHoy(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
}
