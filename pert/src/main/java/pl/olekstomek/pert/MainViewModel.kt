package pl.olekstomek.pert

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.SavedStateHandleSaveableApi
import androidx.lifecycle.viewmodel.compose.saveable
import pl.olekstomek.pert.domain.PertEstimate
import pl.olekstomek.pert.domain.PertField
import pl.olekstomek.pert.domain.PertInput
import pl.olekstomek.pert.domain.PertInputError
import pl.olekstomek.pert.domain.PertInputResult
import pl.olekstomek.pert.domain.PertSummary

/**
 * State of the only screen. It lives in a ViewModel backed by [SavedStateHandle], so it survives rotation,
 * dark-mode/language switches and process death (the old Activity kept saved tasks in plain fields and lost them).
 */
@OptIn(SavedStateHandleSaveableApi::class)
class MainViewModel(savedState: SavedStateHandle) : ViewModel() {

    var optimistic by savedState.saveable { mutableStateOf("") }
        private set
    var mostLikely by savedState.saveable { mutableStateOf("") }
        private set
    var pessimistic by savedState.saveable { mutableStateOf("") }
        private set
    var rememberResults by savedState.saveable { mutableStateOf(false) }
        private set

    /** Errors are shown until the field is edited, so there is no need to keep them across process death. */
    var inputErrors by mutableStateOf(emptyMap<PertField, PertInputError>())
        private set

    // Saved as primitive arrays, which a Bundle can hold: [o1, m1, p1, o2, m2, p2, ...].
    private var savedTasksData by savedState.saveable { mutableStateOf(DoubleArray(0)) }
    private var lastEstimateData by savedState.saveable { mutableStateOf<DoubleArray?>(null) }

    val savedTasks: List<PertEstimate> get() = savedTasksData.toEstimates()
    val summary: PertSummary get() = PertSummary.of(savedTasks)
    val lastEstimate: PertEstimate? get() = lastEstimateData?.toEstimates()?.single()

    fun onInputChange(field: PertField, text: String) {
        when (field) {
            PertField.OPTIMISTIC -> optimistic = text
            PertField.MOST_LIKELY -> mostLikely = text
            PertField.PESSIMISTIC -> pessimistic = text
        }
        // An order error concerns two fields, so editing either one clears both.
        val error = inputErrors[field]
        inputErrors = if (error == PertInputError.WRONG_ORDER) {
            inputErrors.filterValues { it != PertInputError.WRONG_ORDER }
        } else {
            inputErrors - field
        }
    }

    fun onRememberResultsChange(remember: Boolean) {
        rememberResults = remember
    }

    fun calculate() {
        when (val parsed = PertInput.parse(optimistic, mostLikely, pessimistic)) {
            is PertInputResult.Invalid -> inputErrors = parsed.errors
            is PertInputResult.Valid -> {
                inputErrors = emptyMap()
                lastEstimateData = parsed.estimate.toArray()
                if (rememberResults) {
                    savedTasksData += parsed.estimate.toArray()
                }
            }
        }
    }

    fun clearFields() {
        optimistic = ""
        mostLikely = ""
        pessimistic = ""
        inputErrors = emptyMap()
        lastEstimateData = null
    }

    /** @return false when there was nothing to remove. */
    fun removeLastTask(): Boolean {
        if (savedTasksData.isEmpty()) return false
        savedTasksData = savedTasksData.copyOf(savedTasksData.size - FIELDS_PER_TASK)
        return true
    }

    fun removeAllTasks() {
        savedTasksData = DoubleArray(0)
    }

    private companion object {
        const val FIELDS_PER_TASK = 3

        fun PertEstimate.toArray() = doubleArrayOf(optimistic, mostLikely, pessimistic)

        fun DoubleArray.toEstimates(): List<PertEstimate> =
            toList().chunked(FIELDS_PER_TASK) { (o, m, p) -> PertEstimate(o, m, p) }
    }
}
