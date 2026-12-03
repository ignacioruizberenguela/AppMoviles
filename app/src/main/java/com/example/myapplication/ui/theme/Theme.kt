package com.example.myapplication.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Colores de la app en modo claro
private val LightColorScheme = lightColorScheme(
    primary = AzulZaror,
    onPrimary = Color.White,
    primaryContainer = AzulZarorClaro,
    onPrimaryContainer = AzulZarorOscuro,
    secondary = AmbarZaror,
    onSecondary = Color.White,
    secondaryContainer = AmbarZarorClaro,
    onSecondaryContainer = AmbarZarorOscuro,
    tertiary = VerdeAzulado,
    onTertiary = Color.White,
    background = FondoClaro,
    surface = FondoClaro,
    surfaceVariant = SuperficieVariante,
    onSurfaceVariant = TextoSecundario,
    error = RojoEgreso
)

// Colores de la app en modo oscuro
private val DarkColorScheme = darkColorScheme(
    primary = AzulZarorNoche,
    onPrimary = AzulZarorOscuro,
    primaryContainer = AzulZaror,
    onPrimaryContainer = AzulZarorClaro,
    secondary = AmbarZarorNoche,
    onSecondary = AmbarZarorOscuro,
    secondaryContainer = AmbarContenedorNoche,
    onSecondaryContainer = AmbarZarorClaro,
    tertiary = VerdeAzuladoNoche,
    background = FondoOscuro,
    surface = FondoOscuro,
    surfaceVariant = SuperficieVarianteNoche,
    onSurfaceVariant = TextoSecundarioNoche
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    // Siempre usamos los colores de la junta (sin "colores dinámicos" del fondo de pantalla)
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}