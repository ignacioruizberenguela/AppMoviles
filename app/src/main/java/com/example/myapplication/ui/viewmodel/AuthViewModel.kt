package com.example.myapplication.ui.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.myapplication.data.Resultado
import com.example.myapplication.data.ZarorRepository
import com.example.myapplication.model.Rol
import com.example.myapplication.model.Usuario
import com.example.myapplication.util.validarEmail
import com.example.myapplication.util.validarNombre
import com.example.myapplication.util.validarPassword
import com.example.myapplication.util.validarRut
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class AuthViewModel : ViewModel() {

    private val repo = ZarorRepository

    // Usuario con sesión iniciada (null = nadie)
    var usuarioActual by mutableStateOf<Usuario?>(null)
        private set

    // Al crear el ViewModel, recupera la sesión guardada en DataStore (si hay)
    init {
        usuarioActual = repo.usuarioGuardado
    }

    // =====================================================
    // LOGIN
    // =====================================================
    // _loginState: privado, solo el ViewModel lo modifica
    // loginState: público y de solo lectura, la pantalla lo observa
    private val _loginState = MutableStateFlow(LoginUiState())
    val loginState: StateFlow<LoginUiState> = _loginState.asStateFlow()

    fun onLoginEmailChange(valor: String) {
        _loginState.update {
            it.copy(email = valor, errorEmail = validarEmail(valor), errorGeneral = null)
        }
    }

    fun onLoginPasswordChange(valor: String) {
        _loginState.update {
            it.copy(
                password = valor,
                errorPassword = if (valor.isBlank()) "Ingresa tu contraseña" else null,
                errorGeneral = null
            )
        }
    }

    // Pregunta a la API. Si sale bien, llama a alEntrar(rol) para navegar.
    // Sin conexión: intenta con los usuarios guardados en el celular (Room).
    fun iniciarSesion(alEntrar: (Rol) -> Unit) {
        val estado = _loginState.value
        val errorEmail = validarEmail(estado.email)
        val errorPassword = if (estado.password.isBlank()) "Ingresa tu contraseña" else null

        // 1) Errores de formato → se muestran debajo de cada campo
        if (errorEmail != null || errorPassword != null) {
            _loginState.update { it.copy(errorEmail = errorEmail, errorPassword = errorPassword) }
            return
        }

        val email = estado.email.trim()
        _loginState.update { it.copy(cargando = true, errorGeneral = null) }

        // 2) Llamada a la API en una corrutina (no congela la pantalla)
        viewModelScope.launch {
            val usuario: Usuario? = when (val r = repo.login(email, estado.password)) {
                is Resultado.Ok -> r.dato
                is Resultado.Error -> {
                    _loginState.update { it.copy(cargando = false, errorGeneral = r.mensaje) }
                    null
                }
                Resultado.SinConexion -> {
                    // Modo sin conexión: buscamos en Room
                    val local = repo.usuarios.find {
                        it.email.equals(email, ignoreCase = true) && it.password == estado.password
                    }
                    if (local == null) {
                        _loginState.update {
                            it.copy(cargando = false, errorGeneral = "Sin conexión con el servidor y no hay datos guardados para ese mail")
                        }
                    }
                    local
                }
            }

            if (usuario != null) {
                usuarioActual = usuario
                repo.guardarSesion(usuario)
                _loginState.value = LoginUiState()   // limpia el formulario
                alEntrar(usuario.rol)
            }
        }
    }

    // =====================================================
    // REGISTRO
    // =====================================================
    private val _registroState = MutableStateFlow(RegistroUiState())
    val registroState: StateFlow<RegistroUiState> = _registroState.asStateFlow()

    fun onNombreChange(valor: String) {
        _registroState.update { it.copy(nombre = valor, errorNombre = validarNombre(valor), errorGeneral = null) }
    }

    fun onRutChange(valor: String) {
        _registroState.update { it.copy(rut = valor, errorRut = validarRut(valor), errorGeneral = null) }
    }

    fun onRegistroEmailChange(valor: String) {
        _registroState.update { it.copy(email = valor, errorEmail = validarEmail(valor), errorGeneral = null) }
    }

    fun onRegistroPasswordChange(valor: String) {
        _registroState.update { it.copy(password = valor, errorPassword = validarPassword(valor), errorGeneral = null) }
    }

    // Crea la cuenta en la API. Si sale bien, llama a alRegistrarse() para navegar.
    fun registrar(alRegistrarse: () -> Unit) {
        val estado = _registroState.value

        // 1) Validar todos los campos (también los que nunca se tocaron)
        val validado = estado.copy(
            errorNombre = validarNombre(estado.nombre),
            errorRut = validarRut(estado.rut),
            errorEmail = validarEmail(estado.email),
            errorPassword = validarPassword(estado.password)
        )
        if (!validado.sinErrores) {
            _registroState.value = validado
            return
        }

        _registroState.update { it.copy(cargando = true, errorGeneral = null) }

        // 2) La API revisa que no exista otra cuenta con el mismo mail o RUT
        //    y crea al usuario como VECINO
        viewModelScope.launch {
            val r = repo.registrar(
                nombre = estado.nombre.trim(),
                rut = estado.rut.trim(),
                email = estado.email.trim(),
                password = estado.password
            )
            when (r) {
                is Resultado.Ok -> {
                    usuarioActual = r.dato
                    repo.guardarSesion(r.dato)
                    _registroState.value = RegistroUiState()
                    alRegistrarse()
                }
                is Resultado.Error ->
                    _registroState.update { it.copy(cargando = false, errorGeneral = r.mensaje) }
                Resultado.SinConexion ->
                    _registroState.update {
                        it.copy(cargando = false, errorGeneral = "Necesitas conexión con el servidor para crear tu cuenta")
                    }
            }
        }
    }

    // =====================================================
    // SESIÓN
    // =====================================================
    // Modo demo: entra con el primer usuario que tenga ese rol
    fun entrarComoDemo(rol: Rol) {
        usuarioActual = repo.usuarios.firstOrNull { it.rol == rol }
        usuarioActual?.let { repo.guardarSesion(it) }
    }

    fun cerrarSesion() {
        repo.borrarSesion()
        usuarioActual = null
        _loginState.value = LoginUiState()
        _registroState.value = RegistroUiState()
    }
}