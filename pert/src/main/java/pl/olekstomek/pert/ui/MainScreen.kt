package pl.olekstomek.pert.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import pl.olekstomek.pert.MainViewModel
import pl.olekstomek.pert.R
import pl.olekstomek.pert.domain.PertEstimate
import pl.olekstomek.pert.domain.PertField
import pl.olekstomek.pert.domain.PertInputError
import pl.olekstomek.pert.domain.PertSummary
import pl.olekstomek.pert.ui.theme.PertTheme
import java.text.NumberFormat

private const val MAX_INPUT_LENGTH = 8

/** Everything [MainContent] needs to draw the screen. Kept separate from the ViewModel for previews and UI tests. */
data class MainScreenState(
    val optimistic: String = "",
    val mostLikely: String = "",
    val pessimistic: String = "",
    val inputErrors: Map<PertField, PertInputError> = emptyMap(),
    val rememberResults: Boolean = false,
    val lastEstimate: PertEstimate? = null,
    val savedTasks: List<PertEstimate> = emptyList(),
    val summary: PertSummary = PertSummary.of(emptyList()),
)

class MainScreenActions(
    val onInputChange: (PertField, String) -> Unit = { _, _ -> },
    val onRememberResultsChange: (Boolean) -> Unit = {},
    val onCalculate: () -> Unit = {},
    val onRemoveLastTask: () -> Unit = {},
    val onRemoveAllTasks: () -> Unit = {},
    val onClearFields: () -> Unit = {},
    val onShare: () -> Unit = {},
    val onOpenGitHub: () -> Unit = {},
    val onOpenMoreApps: () -> Unit = {},
)

@Composable
fun MainScreen(
    viewModel: MainViewModel,
    onShare: () -> Unit,
    onOpenGitHub: () -> Unit,
    onOpenMoreApps: () -> Unit,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val tasksRemovedMessage = stringResource(R.string.tasks_removed)
    val undoLabel = stringResource(R.string.undo)

    MainContent(
        state = MainScreenState(
            optimistic = viewModel.optimistic,
            mostLikely = viewModel.mostLikely,
            pessimistic = viewModel.pessimistic,
            inputErrors = viewModel.inputErrors,
            rememberResults = viewModel.rememberResults,
            lastEstimate = viewModel.lastEstimate,
            savedTasks = viewModel.savedTasks,
            summary = viewModel.summary,
        ),
        actions = MainScreenActions(
            onInputChange = viewModel::onInputChange,
            onRememberResultsChange = viewModel::onRememberResultsChange,
            onCalculate = viewModel::calculate,
            onRemoveLastTask = viewModel::removeLastTask,
            onRemoveAllTasks = {
                viewModel.removeAllTasks()
                // "Remove all" has no confirmation dialog, so offer a way back instead.
                scope.launch {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    val result = snackbarHostState.showSnackbar(
                        message = tasksRemovedMessage,
                        actionLabel = undoLabel,
                        duration = SnackbarDuration.Long,
                    )
                    if (result == SnackbarResult.ActionPerformed) viewModel.undoRemoveAllTasks()
                }
            },
            onClearFields = viewModel::clearFields,
            onShare = onShare,
            onOpenGitHub = onOpenGitHub,
            onOpenMoreApps = onOpenMoreApps,
        ),
        snackbarHostState = snackbarHostState,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainContent(
    state: MainScreenState,
    actions: MainScreenActions,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.app_name)) },
                actions = { TopBarActions(actions) },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Keep a readable width on tablets, foldables and in landscape.
            val sectionModifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxWidth()
            EstimateInputCard(state, actions, sectionModifier)
            state.lastEstimate?.let { ResultCard(it, sectionModifier) }
            TaskListCard(state.savedTasks, state.summary, actions, sectionModifier)
        }
    }
}

@Composable
private fun TopBarActions(actions: MainScreenActions) {
    IconButton(onClick = actions.onShare) {
        Icon(painterResource(R.drawable.ic_share), contentDescription = stringResource(R.string.share))
    }
    var menuOpen by remember { mutableStateOf(false) }
    IconButton(onClick = { menuOpen = true }) {
        Icon(painterResource(R.drawable.ic_more_vert), contentDescription = stringResource(R.string.more_options))
    }
    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
        DropdownMenuItem(
            text = { Text(stringResource(R.string.clear_fields)) },
            onClick = { menuOpen = false; actions.onClearFields() },
        )
        DropdownMenuItem(
            text = { Text(stringResource(R.string.about_github)) },
            onClick = { menuOpen = false; actions.onOpenGitHub() },
        )
        DropdownMenuItem(
            text = { Text(stringResource(R.string.more_apps)) },
            onClick = { menuOpen = false; actions.onOpenMoreApps() },
        )
    }
}

@Composable
private fun EstimateInputCard(state: MainScreenState, actions: MainScreenActions, modifier: Modifier) {
    val focusManager = LocalFocusManager.current
    ElevatedCard(modifier) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.estimate_title), style = MaterialTheme.typography.titleLarge)
            Text(
                stringResource(R.string.estimate_description),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            EstimateField(
                field = PertField.OPTIMISTIC,
                value = state.optimistic,
                label = R.string.optimistic_time,
                hint = R.string.optimistic_time_hint,
                error = state.inputErrors[PertField.OPTIMISTIC],
                onValueChange = actions.onInputChange,
            )
            EstimateField(
                field = PertField.MOST_LIKELY,
                value = state.mostLikely,
                label = R.string.most_likely_time,
                hint = R.string.most_likely_time_hint,
                error = state.inputErrors[PertField.MOST_LIKELY],
                onValueChange = actions.onInputChange,
            )
            EstimateField(
                field = PertField.PESSIMISTIC,
                value = state.pessimistic,
                label = R.string.pessimistic_time,
                hint = R.string.pessimistic_time_hint,
                error = state.inputErrors[PertField.PESSIMISTIC],
                onValueChange = actions.onInputChange,
                imeAction = ImeAction.Done,
                onDone = {
                    focusManager.clearFocus()
                    actions.onCalculate()
                },
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .toggleable(
                        value = state.rememberResults,
                        role = Role.Switch,
                        onValueChange = actions.onRememberResultsChange,
                    )
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.remember_results), style = MaterialTheme.typography.bodyLarge)
                    Text(
                        stringResource(R.string.remember_results_description),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.size(16.dp))
                // The whole row is clickable, so the switch itself has no own click handler.
                Switch(checked = state.rememberResults, onCheckedChange = null)
            }
            Button(
                onClick = {
                    focusManager.clearFocus()
                    actions.onCalculate()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("calculate"),
            ) {
                Text(stringResource(R.string.calculate_estimate))
            }
        }
    }
}

@Composable
private fun EstimateField(
    field: PertField,
    value: String,
    label: Int,
    hint: Int,
    error: PertInputError?,
    onValueChange: (PertField, String) -> Unit,
    imeAction: ImeAction = ImeAction.Next,
    onDone: () -> Unit = {},
) {
    OutlinedTextField(
        value = value,
        onValueChange = { if (it.length <= MAX_INPUT_LENGTH) onValueChange(field, it) },
        modifier = Modifier
            .fillMaxWidth()
            .testTag(field.name),
        label = { Text(stringResource(label)) },
        placeholder = { Text(stringResource(hint)) },
        supportingText = error?.let { { Text(stringResource(it.messageRes())) } },
        isError = error != null,
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = imeAction),
        keyboardActions = KeyboardActions(onDone = { onDone() }),
    )
}

private fun PertInputError.messageRes() = when (this) {
    PertInputError.EMPTY -> R.string.error_empty
    PertInputError.NOT_A_NUMBER -> R.string.error_not_a_number
    PertInputError.WRONG_ORDER -> R.string.error_wrong_order
}

@Composable
private fun ResultCard(estimate: PertEstimate, modifier: Modifier) {
    Card(
        // TalkBack reads the new result after "Calculate", without the user having to look for it.
        modifier = modifier
            .testTag("result")
            .semantics { liveRegion = LiveRegionMode.Polite },
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(stringResource(R.string.result_title), style = MaterialTheme.typography.titleLarge)
            Text(
                stringResource(
                    R.string.result_values,
                    estimate.optimistic.formatInput(),
                    estimate.mostLikely.formatInput(),
                    estimate.pessimistic.formatInput(),
                ),
                style = MaterialTheme.typography.bodyMedium,
            )
            Spacer(Modifier.size(4.dp))
            StatRow(R.string.expected_time, stringResource(R.string.value_1f, estimate.expectedTime), emphasize = true)
            StatRow(R.string.standard_deviation, stringResource(R.string.value_1f, estimate.standardDeviation))
            StatRow(
                R.string.range_95,
                stringResource(R.string.range_value, estimate.range95.start, estimate.range95.endInclusive),
            )
        }
    }
}

@Composable
private fun TaskListCard(
    tasks: List<PertEstimate>,
    summary: PertSummary,
    actions: MainScreenActions,
    modifier: Modifier,
) {
    ElevatedCard(modifier) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                stringResource(R.string.saved_tasks_title, tasks.size),
                style = MaterialTheme.typography.titleLarge,
            )
            if (tasks.isEmpty()) {
                Text(
                    stringResource(R.string.saved_tasks_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                tasks.forEachIndexed { index, task ->
                    // The visual row is terse ("#1  1 / 3 / 12  →  4.2 ± 1.8"), so a screen reader gets words.
                    val description = stringResource(
                        R.string.saved_task_description,
                        index + 1,
                        task.optimistic.formatInput(),
                        task.mostLikely.formatInput(),
                        task.pessimistic.formatInput(),
                        task.expectedTime,
                        task.standardDeviation,
                    )
                    Text(
                        stringResource(
                            R.string.saved_task_row,
                            index + 1,
                            task.optimistic.formatInput(),
                            task.mostLikely.formatInput(),
                            task.pessimistic.formatInput(),
                            task.expectedTime,
                            task.standardDeviation,
                        ),
                        modifier = Modifier.semantics { contentDescription = description },
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                HorizontalDivider(Modifier.padding(vertical = 4.dp))
                Text(stringResource(R.string.summary_title), style = MaterialTheme.typography.titleMedium)
                StatRow(R.string.expected_time, stringResource(R.string.value_1f, summary.expectedTime), emphasize = true)
                StatRow(R.string.standard_deviation, stringResource(R.string.value_1f, summary.standardDeviation))
                StatRow(
                    R.string.range_95,
                    stringResource(R.string.range_value, summary.range95.start, summary.range95.endInclusive),
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = actions.onRemoveLastTask,
                    enabled = tasks.isNotEmpty(),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(painterResource(R.drawable.ic_undo), contentDescription = null, Modifier.size(18.dp))
                    Spacer(Modifier.size(8.dp))
                    Text(stringResource(R.string.remove_last_task))
                }
                OutlinedButton(
                    onClick = actions.onRemoveAllTasks,
                    enabled = tasks.isNotEmpty(),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(painterResource(R.drawable.ic_delete), contentDescription = null, Modifier.size(18.dp))
                    Spacer(Modifier.size(8.dp))
                    Text(stringResource(R.string.remove_all_tasks))
                }
            }
        }
    }
}

@Composable
private fun StatRow(label: Int, value: String, emphasize: Boolean = false) {
    // One focus stop per row, so TalkBack reads "Expected duration, 4.2" instead of two separate items.
    Row(
        Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(stringResource(label), Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        Text(
            value,
            style = if (emphasize) MaterialTheme.typography.titleLarge else MaterialTheme.typography.bodyLarge,
            fontWeight = if (emphasize) FontWeight.Bold else null,
        )
    }
}

/** Shows what the user typed in the current locale: 2 -> "2", 1.5 -> "1,5" in Polish. */
private fun Double.formatInput(): String =
    NumberFormat.getNumberInstance().apply { maximumFractionDigits = 2 }.format(this)

@Preview(showBackground = true, widthDp = 400, heightDp = 1100)
@Composable
private fun MainContentPreview() {
    val tasks = listOf(PertEstimate(1.0, 3.0, 12.0), PertEstimate(2.0, 4.0, 6.0))
    PertTheme(dynamicColor = false) {
        MainContent(
            state = MainScreenState(
                optimistic = "2",
                mostLikely = "4",
                pessimistic = "6",
                rememberResults = true,
                lastEstimate = tasks.last(),
                savedTasks = tasks,
                summary = PertSummary.of(tasks),
            ),
            actions = MainScreenActions(),
        )
    }
}

@Preview(showBackground = true, widthDp = 400)
@Composable
private fun MainContentErrorsPreview() {
    PertTheme(dynamicColor = false) {
        MainContent(
            state = MainScreenState(
                optimistic = "5",
                mostLikely = "3",
                inputErrors = mapOf(
                    PertField.OPTIMISTIC to PertInputError.WRONG_ORDER,
                    PertField.MOST_LIKELY to PertInputError.WRONG_ORDER,
                    PertField.PESSIMISTIC to PertInputError.EMPTY,
                ),
            ),
            actions = MainScreenActions(),
        )
    }
}
