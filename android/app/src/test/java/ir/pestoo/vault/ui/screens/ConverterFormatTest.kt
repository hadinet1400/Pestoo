package ir.pestoo.vault.ui.screens

import org.junit.Assert.assertEquals
import org.junit.Test

class ConverterFormatTest {

    @Test
    fun `drops trailing zeros`() {
        assertEquals("100", formatNumber(100.0, false))
        assertEquals("2.5", formatNumber(2.5, false))
        assertEquals("0.001", formatNumber(0.001, false))
    }

    @Test
    fun `rounds to six decimals`() {
        assertEquals("0.333333", formatNumber(1.0 / 3.0, false))
    }

    @Test
    fun `never shows scientific notation for large numbers`() {
        assertEquals("1000000000000", formatNumber(1e12, false))
    }

    @Test
    fun `persian output uses persian digits and decimal separator`() {
        assertEquals("۲٫۵", formatNumber(2.5, true))
    }

    @Test
    fun `non finite values become a dash`() {
        assertEquals("—", formatNumber(Double.NaN, false))
    }
}
