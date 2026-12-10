package pl.olekstomek.pert.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class PertInputTest {

    @Test
    fun `parses valid input`() {
        assertEquals(
            PertInputResult.Valid(PertEstimate(1.0, 3.0, 12.0)),
            PertInput.parse("1", "3", "12"),
        )
    }

    @Test
    fun `accepts comma as decimal separator and surrounding spaces`() {
        assertEquals(
            PertInputResult.Valid(PertEstimate(1.5, 2.25, 4.0)),
            PertInput.parse(" 1,5", "2.25 ", "4"),
        )
    }

    @Test
    fun `accepts equal values`() {
        assertEquals(PertInputResult.Valid(PertEstimate(2.0, 2.0, 5.0)), PertInput.parse("2", "2", "5"))
        assertEquals(PertInputResult.Valid(PertEstimate(3.0, 3.0, 3.0)), PertInput.parse("3", "3", "3"))
    }

    @Test
    fun `reports empty and malformed fields`() {
        assertEquals(
            PertInputResult.Invalid(
                mapOf(
                    PertField.OPTIMISTIC to PertInputError.EMPTY,
                    PertField.MOST_LIKELY to PertInputError.NOT_A_NUMBER,
                    PertField.PESSIMISTIC to PertInputError.NOT_A_NUMBER,
                ),
            ),
            PertInput.parse("", ".", "-1"),
        )
    }

    @Test
    fun `optimistic greater than most likely marks both fields`() {
        assertEquals(
            PertInputResult.Invalid(
                mapOf(
                    PertField.OPTIMISTIC to PertInputError.WRONG_ORDER,
                    PertField.MOST_LIKELY to PertInputError.WRONG_ORDER,
                ),
            ),
            PertInput.parse("5", "3", "12"),
        )
    }

    @Test
    fun `most likely greater than pessimistic marks both fields`() {
        assertEquals(
            PertInputResult.Invalid(
                mapOf(
                    PertField.MOST_LIKELY to PertInputError.WRONG_ORDER,
                    PertField.PESSIMISTIC to PertInputError.WRONG_ORDER,
                ),
            ),
            PertInput.parse("1", "13", "12"),
        )
    }

    @Test
    fun `accepts a separator without digits on one side`() {
        assertEquals(PertInputResult.Valid(PertEstimate(0.5, 2.0, 3.0)), PertInput.parse(",5", "2.", "3"))
    }

    @Test
    fun `rejects exponents, type suffixes, hex and special values`() {
        // All of these are valid for String.toDoubleOrNull (Java's floating-point literal grammar).
        for (text in listOf("1e3", "9e307", "5d", "5f", "0x1p3", "Infinity", "NaN", "+1", "1,5,0", "1 5")) {
            assertEquals(
                text,
                PertInputResult.Invalid(mapOf(PertField.OPTIMISTIC to PertInputError.NOT_A_NUMBER)),
                PertInput.parse(text, "1", "2"),
            )
        }
    }
}
