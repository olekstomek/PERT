package pl.olekstomek.pert.domain

enum class PertField { OPTIMISTIC, MOST_LIKELY, PESSIMISTIC }

enum class PertInputError {
    /** The field is empty. */
    EMPTY,

    /** The text is not a non-negative number. */
    NOT_A_NUMBER,

    /** The value breaks the `optimistic <= most likely <= pessimistic` order. */
    WRONG_ORDER,
}

sealed interface PertInputResult {
    data class Valid(val estimate: PertEstimate) : PertInputResult
    data class Invalid(val errors: Map<PertField, PertInputError>) : PertInputResult
}

object PertInput {

    /** "12", "1.5", "1,5", "2." or ".5": digits with at most one decimal separator, no sign or exponent. */
    private val PLAIN_DECIMAL = Regex("""\d+([.,]\d*)?|[.,]\d+""")

    /**
     * Parses the three text fields typed by the user. Accepts both "1.5" and "1,5", because
     * the decimal keyboard shows a comma in many locales (Polish included).
     *
     * Only plain decimals are accepted. [String.toDoubleOrNull] alone would also take "1e9", "5d", "0x1p3"
     * or "Infinity" (Java's floating-point literal grammar), and "9e307" would overflow the expected time
     * to infinity.
     */
    fun parse(optimistic: String, mostLikely: String, pessimistic: String): PertInputResult {
        val texts = mapOf(
            PertField.OPTIMISTIC to optimistic,
            PertField.MOST_LIKELY to mostLikely,
            PertField.PESSIMISTIC to pessimistic,
        )
        val errors = mutableMapOf<PertField, PertInputError>()
        val values = mutableMapOf<PertField, Double>()
        for ((field, text) in texts) {
            val trimmed = text.trim()
            val value = if (PLAIN_DECIMAL.matches(trimmed)) trimmed.replace(',', '.').toDoubleOrNull() else null
            when {
                trimmed.isEmpty() -> errors[field] = PertInputError.EMPTY
                value == null -> errors[field] = PertInputError.NOT_A_NUMBER

                else -> values[field] = value
            }
        }
        if (errors.isNotEmpty()) return PertInputResult.Invalid(errors)

        val o = values.getValue(PertField.OPTIMISTIC)
        val m = values.getValue(PertField.MOST_LIKELY)
        val p = values.getValue(PertField.PESSIMISTIC)
        if (o > m) {
            errors[PertField.OPTIMISTIC] = PertInputError.WRONG_ORDER
            errors[PertField.MOST_LIKELY] = PertInputError.WRONG_ORDER
        }
        if (m > p) {
            errors[PertField.MOST_LIKELY] = PertInputError.WRONG_ORDER
            errors[PertField.PESSIMISTIC] = PertInputError.WRONG_ORDER
        }
        if (o > p) {
            errors[PertField.OPTIMISTIC] = PertInputError.WRONG_ORDER
            errors[PertField.PESSIMISTIC] = PertInputError.WRONG_ORDER
        }
        return if (errors.isEmpty()) PertInputResult.Valid(PertEstimate(o, m, p)) else PertInputResult.Invalid(errors)
    }
}
