package pl.olekstomek.pert

import androidx.lifecycle.SavedStateHandle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import pl.olekstomek.pert.domain.PertEstimate
import pl.olekstomek.pert.domain.PertField
import pl.olekstomek.pert.domain.PertInputError

class MainViewModelTest {

    private val viewModel = MainViewModel(SavedStateHandle())

    private fun MainViewModel.enter(o: String, m: String, p: String) {
        onInputChange(PertField.OPTIMISTIC, o)
        onInputChange(PertField.MOST_LIKELY, m)
        onInputChange(PertField.PESSIMISTIC, p)
    }

    @Test
    fun `calculate shows result without saving when remember is off`() {
        viewModel.enter("1", "3", "12")

        viewModel.calculate()

        assertEquals(PertEstimate(1.0, 3.0, 12.0), viewModel.lastEstimate)
        assertTrue(viewModel.savedTasks.isEmpty())
    }

    @Test
    fun `calculate saves tasks when remember is on`() {
        viewModel.onRememberResultsChange(true)
        viewModel.enter("1", "3", "12")
        viewModel.calculate()
        viewModel.enter("2", "2", "2")
        viewModel.calculate()

        assertEquals(listOf(PertEstimate(1.0, 3.0, 12.0), PertEstimate(2.0, 2.0, 2.0)), viewModel.savedTasks)
        assertEquals(2, viewModel.summary.taskCount)
    }

    @Test
    fun `invalid input reports errors and keeps previous result`() {
        viewModel.enter("1", "3", "12")
        viewModel.calculate()
        viewModel.enter("5", "3", "")

        viewModel.calculate()

        assertEquals(mapOf(PertField.PESSIMISTIC to PertInputError.EMPTY), viewModel.inputErrors)
        assertEquals(PertEstimate(1.0, 3.0, 12.0), viewModel.lastEstimate)
    }

    @Test
    fun `editing a field with an order error clears the error on both fields`() {
        viewModel.enter("5", "3", "12")
        viewModel.calculate()
        assertEquals(PertInputError.WRONG_ORDER, viewModel.inputErrors[PertField.MOST_LIKELY])

        viewModel.onInputChange(PertField.OPTIMISTIC, "1")

        assertTrue(viewModel.inputErrors.isEmpty())
    }

    @Test
    fun `remove last on empty list does nothing`() {
        viewModel.removeLastTask()

        assertTrue(viewModel.savedTasks.isEmpty())
    }

    @Test
    fun `remove last and remove all`() {
        viewModel.onRememberResultsChange(true)
        repeat(3) {
            viewModel.enter("1", "2", "${3 + it}")
            viewModel.calculate()
        }

        viewModel.removeLastTask()
        assertEquals(2, viewModel.savedTasks.size)
        assertEquals(PertEstimate(1.0, 2.0, 4.0), viewModel.savedTasks.last())

        viewModel.removeAllTasks()
        assertTrue(viewModel.savedTasks.isEmpty())
    }

    @Test
    fun `undo brings back removed tasks before the ones added since`() {
        viewModel.onRememberResultsChange(true)
        viewModel.enter("1", "2", "3")
        viewModel.calculate()
        viewModel.removeAllTasks()
        viewModel.enter("4", "5", "6")
        viewModel.calculate()

        viewModel.undoRemoveAllTasks()

        assertEquals(listOf(PertEstimate(1.0, 2.0, 3.0), PertEstimate(4.0, 5.0, 6.0)), viewModel.savedTasks)
        // A second undo has nothing left to restore.
        viewModel.undoRemoveAllTasks()
        assertEquals(2, viewModel.savedTasks.size)
    }

    @Test
    fun `clear fields empties inputs and result`() {
        viewModel.enter("1", "3", "12")
        viewModel.calculate()

        viewModel.clearFields()

        assertEquals("", viewModel.optimistic)
        assertNull(viewModel.lastEstimate)
    }
}
