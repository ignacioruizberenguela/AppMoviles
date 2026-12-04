package com.example.myapplication.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

// Pruebas de las validaciones de los formularios (Login, Registro, Admin)
class ValidacionesTest {

    // ---------- RUT (módulo 11) ----------
    @Test
    fun rutValido_aceptaRutsCorrectos() {
        assertTrue(rutValido("11.111.111-1"))
        assertTrue(rutValido("12.345.678-5"))
        assertTrue(rutValido("12345678-5"))      // sin puntos
        assertTrue(rutValido("123456785"))       // sin guion
    }

    @Test
    fun rutValido_aceptaDigitoK_enMayusculaYMinuscula() {
        assertTrue(rutValido("10.000.013-K"))
        assertTrue(rutValido("10.000.013-k"))
    }

    @Test
    fun rutValido_rechazaDigitoVerificadorIncorrecto() {
        assertFalse(rutValido("12.345.678-0"))
        assertFalse(rutValido("11.111.111-2"))
    }

    @Test
    fun rutValido_rechazaTextoRaroOMuyCorto() {
        assertFalse(rutValido("abc"))
        assertFalse(rutValido("1"))
        assertFalse(rutValido("12.3A5.678-5"))
    }

    @Test
    fun limpiarRut_quitaPuntosYGuion() {
        assertEquals("12345678K", limpiarRut(" 12.345.678-k "))
    }

    @Test
    fun validarRut_devuelveMensajes() {
        assertEquals("Ingresa tu RUT", validarRut(""))
        assertEquals("RUT inválido (ej: 12.345.678-5)", validarRut("12.345.678-0"))
        assertNull(validarRut("12.345.678-5"))
    }

    // ---------- Mail ----------
    @Test
    fun validarEmail_aceptaMailCorrecto() {
        assertNull(validarEmail("maria@correo.cl"))
        assertNull(validarEmail("  maria.gonzalez+zaror@correo.cl  "))   // con espacios alrededor
    }

    @Test
    fun validarEmail_rechazaMailsMalos() {
        assertEquals("Ingresa tu mail", validarEmail("   "))
        assertEquals("Mail no válido", validarEmail("maria@correo"))
        assertEquals("Mail no válido", validarEmail("maria.correo.cl"))
        assertEquals("Mail no válido", validarEmail("maria @correo.cl"))
    }

    // ---------- Nombre y contraseña ----------
    @Test
    fun validarNombre_exigeMinimo3Letras() {
        assertEquals("Ingresa tu nombre", validarNombre(""))
        assertEquals("El nombre es muy corto", validarNombre(" Al "))
        assertNull(validarNombre("Ana"))
    }

    @Test
    fun validarPassword_exigeMinimo4Caracteres() {
        assertNotNull(validarPassword(""))
        assertEquals("Mínimo 4 caracteres", validarPassword("123"))
        assertNull(validarPassword("1234"))
    }
}
