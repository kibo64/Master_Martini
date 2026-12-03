package com.example.master_martini.viewmodel

import org.junit.Assert.assertEquals
import org.junit.Test

class AcademiaViewModelTest {

    @Test
    fun extraerYoutubeId_debeObtenerIdDesdeYoutube() {
        val resultado = extraerYoutubeId(
            "https://www.youtube.com/watch?v=abcdefghijk"
        )

        assertEquals("abcdefghijk", resultado)
    }

    @Test
    fun extraerYoutubeId_debeObtenerIdDesdeYoutubeCorto() {
        val resultado = extraerYoutubeId(
            "https://youtu.be/abcdefghijk"
        )

        assertEquals("abcdefghijk", resultado)
    }

    @Test
    fun extraerYoutubeId_debeRetornarVacioCuandoEsNulo() {
        val resultado = extraerYoutubeId(null)

        assertEquals("", resultado)
    }

    @Test
    fun formatearDuracion_debeConvertirSegundosAMinutos() {
        val resultado = formatearDuracion(120)

        assertEquals("2 min", resultado)
    }

    @Test
    fun formatearDuracion_debeMostrarMinutosYSegundos() {
        val resultado = formatearDuracion(125)

        assertEquals("2:05 min", resultado)
    }

    @Test
    fun formatearDuracion_debeRetornarVacioCuandoEsNulo() {
        val resultado = formatearDuracion(null)

        assertEquals("", resultado)
    }
}
