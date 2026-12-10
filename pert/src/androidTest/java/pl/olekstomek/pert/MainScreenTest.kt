package pl.olekstomek.pert

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import pl.olekstomek.pert.domain.PertField

@RunWith(AndroidJUnit4::class)
class MainScreenTest {

    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun calculatingValidInputShowsResult() {
        compose.onNodeWithTag(PertField.OPTIMISTIC.name).performTextInput("1")
        compose.onNodeWithTag(PertField.MOST_LIKELY.name).performTextInput("3")
        compose.onNodeWithTag(PertField.PESSIMISTIC.name).performTextInput("12")

        compose.onNodeWithTag("calculate").performClick()

        compose.onNodeWithTag("result").assertIsDisplayed()
    }

    @Test
    fun resultSurvivesActivityRecreation() {
        compose.onNodeWithTag(PertField.OPTIMISTIC.name).performTextInput("1")
        compose.onNodeWithTag(PertField.MOST_LIKELY.name).performTextInput("3")
        compose.onNodeWithTag(PertField.PESSIMISTIC.name).performTextInput("12")
        compose.onNodeWithTag("calculate").performClick()

        compose.activityRule.scenario.recreate()

        compose.onNodeWithTag("result").assertIsDisplayed()
    }
}
