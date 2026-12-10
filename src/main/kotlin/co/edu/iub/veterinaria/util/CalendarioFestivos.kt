package co.edu.iub.veterinaria.util

import java.time.LocalDate
import java.util.concurrent.ConcurrentHashMap

/**
 * Festivos colombianos: fijos, trasladados al lunes (Ley Emiliani)
 * y los que dependen de la Semana Santa.
 */
object CalendarioFestivos {

    private val cache = ConcurrentHashMap<Int, Set<LocalDate>>()

    fun esFestivo(fecha: LocalDate): Boolean = festivos(fecha.year).contains(fecha)

    fun festivos(anio: Int): Set<LocalDate> = cache.getOrPut(anio) { calcular(anio) }

    private fun calcular(anio: Int): Set<LocalDate> {
        val festivos = mutableSetOf<LocalDate>()

        listOf(1 to 1, 5 to 1, 7 to 20, 8 to 7, 12 to 8, 12 to 25).forEach { (mes, dia) ->
            festivos += LocalDate.of(anio, mes, dia)
        }

        listOf(1 to 6, 3 to 19, 6 to 29, 8 to 15, 10 to 12, 11 to 1, 11 to 11)
            .forEach { (mes, dia) ->
                festivos += siguienteLunes(LocalDate.of(anio, mes, dia))
            }

        val pascua = domingoPascua(anio)
        listOf(-3L, -2L, 43L, 64L, 71L).forEach { festivos += pascua.plusDays(it) }

        return festivos
    }

    private fun siguienteLunes(fecha: LocalDate): LocalDate {
        val dias = (8 - fecha.dayOfWeek.value) % 7
        return fecha.plusDays(dias.toLong())
    }

    private fun domingoPascua(anio: Int): LocalDate {
        val a = anio % 19
        val b = anio / 100
        val c = anio % 100
        val d = b / 4
        val e = b % 4
        val f = (b + 8) / 25
        val g = (b - f + 1) / 3
        val h = (19 * a + b - d - g + 15) % 30
        val i = c / 4
        val k = c % 4
        val l = (32 + 2 * e + 2 * i - h - k) % 7
        val m = (a + 11 * h + 22 * l) / 451
        val mes = (h + l - 7 * m + 114) / 31
        val dia = ((h + l - 7 * m + 114) % 31) + 1
        return LocalDate.of(anio, mes, dia)
    }
}
