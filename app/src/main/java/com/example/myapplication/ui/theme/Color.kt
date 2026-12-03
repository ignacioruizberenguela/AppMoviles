package com.example.myapplication.ui.theme

import androidx.compose.ui.graphics.Color

// ---------- Paleta Junta Zaror (modo claro) ----------
val AzulZaror = Color(0xFF1F4E79)           // color principal
val AzulZarorClaro = Color(0xFFD3E4F7)      // fondos de tarjetas y header
val AzulZarorOscuro = Color(0xFF0A2540)     // texto sobre azul claro
val AmbarZaror = Color(0xFFB26A00)          // color secundario
val AmbarZarorClaro = Color(0xFFFFDDB3)
val AmbarZarorOscuro = Color(0xFF2B1700)
val VerdeAzulado = Color(0xFF2E7D6B)        // terciario
val FondoClaro = Color(0xFFF8F7F4)          // fondo cálido, no blanco puro
val SuperficieVariante = Color(0xFFE3E6EA)  // tarjetas grises
val TextoSecundario = Color(0xFF44474C)

// ---------- Paleta Junta Zaror (modo oscuro) ----------
val AzulZarorNoche = Color(0xFFA4C8F0)
val AmbarZarorNoche = Color(0xFFFFB95C)
val AmbarContenedorNoche = Color(0xFF6A3F00)
val VerdeAzuladoNoche = Color(0xFF7FD6C0)
val FondoOscuro = Color(0xFF111417)
val SuperficieVarianteNoche = Color(0xFF2C3136)
val TextoSecundarioNoche = Color(0xFFC3C7CC)

// ---------- Colores para movimientos ----------
val VerdeIngreso = Color(0xFF2E7D32)
val RojoEgreso = Color(0xFFC62828)

// ---------- Estados de reserva ----------
val EstadoPendiente = Color(0xFFB26A00)   // ámbar
val EstadoAprobada = Color(0xFF1565C0)    // azul
val EstadoPagada = VerdeIngreso           // verde (mismo que los ingresos)
val EstadoRechazada = RojoEgreso          // rojo (mismo que los egresos)