package cl.duoc.esfocar.domain

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Locale
import java.util.TimeZone

class FormattersTest {
    @Test
    fun size_eligeLaUnidadCorrecta() {
        assertEquals("512 B", Formatters.size(512, Locale.US))
        assertEquals("1.5 KB", Formatters.size(1536, Locale.US))
        assertEquals("2.0 MB", Formatters.size(2L * 1024 * 1024, Locale.US))
    }

    @Test
    fun date_usaFormatoDiaMesAnioHora() {
        assertEquals("01/01/1970 00:00", Formatters.date(0L, Locale.US, TimeZone.getTimeZone("UTC")))
    }
}
