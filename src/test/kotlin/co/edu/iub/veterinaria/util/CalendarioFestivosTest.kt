package co.edu.iub.veterinaria.util

import org.junit.jupiter.api.Test
import java.time.LocalDate
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CalendarioFestivosTest {

    @Test
    fun `reconoce fijos, trasladados y Semana Santa`() {
        assertTrue(CalendarioFestivos.esFestivo(LocalDate.of(2026, 1, 1)))
        assertTrue(CalendarioFestivos.esFestivo(LocalDate.of(2026, 1, 12)))
        assertTrue(CalendarioFestivos.esFestivo(LocalDate.of(2026, 4, 3)))
        assertTrue(CalendarioFestivos.esFestivo(LocalDate.of(2026, 11, 16)))
    }

    @Test
    fun `no marca un dia habil`() {
        assertFalse(CalendarioFestivos.esFestivo(LocalDate.of(2026, 11, 17)))
    }
}
