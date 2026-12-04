package com.example.myapplication.ui

import com.example.myapplication.model.Categoria
import com.example.myapplication.model.TipoMovimiento
import com.example.myapplication.ui.viewmodel.TesoreriaViewModel
import com.example.myapplication.ui.viewmodel.formatoPesos
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

// Pruebas de las reglas de Tesorería
class TesoreriaTest {

    private val viewModel = TesoreriaViewModel()

    @Test
    fun categoriasPara_ingreso_incluyeArriendoYNoCuentas() {
        val categorias = viewModel.categoriasPara(TipoMovimiento.INGRESO)
        assertTrue(Categoria.ARRIENDO in categorias)
        assertTrue(Categoria.CUOTA in categorias)
        assertFalse(Categoria.LUZ in categorias)
    }

    @Test
    fun categoriasPara_egreso_incluyeCuentasYNoArriendo() {
        val categorias = viewModel.categoriasPara(TipoMovimiento.EGRESO)
        assertTrue(Categoria.LUZ in categorias)
        assertTrue(Categoria.MANTENCION in categorias)
        assertFalse(Categoria.ARRIENDO in categorias)
    }

    @Test
    fun categoriasPara_otro_estaEnAmbosTipos() {
        assertTrue(Categoria.OTRO in viewModel.categoriasPara(TipoMovimiento.INGRESO))
        assertTrue(Categoria.OTRO in viewModel.categoriasPara(TipoMovimiento.EGRESO))
    }

    @Test
    fun formatoPesos_usaPuntoDeMiles() {
        assertEquals("$0", formatoPesos(0))
        assertEquals("$25.000", formatoPesos(25000))
        assertEquals("$1.234.567", formatoPesos(1234567))
    }
}
