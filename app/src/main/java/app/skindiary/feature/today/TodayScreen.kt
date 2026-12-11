package app.skindiary.feature.today

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.skindiary.R
import app.skindiary.domain.Product
import app.skindiary.domain.Routine
import app.skindiary.ui.components.ScreenScaffold
import app.skindiary.ui.labelRes
import app.skindiary.ui.messageRes

@Composable
fun TodayScreen(
    onEditGoals: () -> Unit,
    viewModel: TodayViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LifecycleResumeEffect(viewModel) {
        viewModel.refreshDate()
        onPauseOrDispose { }
    }

    ScreenScaffold(
        eyebrow = stringResource(R.string.eyebrow_today),
        title = stringResource(R.string.title_today),
    ) {
        val current = state ?: return@ScreenScaffold
        when {
            !current.profile.isCompleted -> {
                Text(stringResource(R.string.today_intro))
                TextButton(onClick = onEditGoals) {
                    Text(stringResource(R.string.today_fill_goals))
                }
            }

            else -> {
                if (!current.hasProducts) {
                    Text(stringResource(R.string.today_empty_shelf))
                } else {
                    HighlightCard(current.routine)
                    RoutineSteps(current, onDone = viewModel::setDone)
                    Notes(current.routine)
                }
                TextButton(onClick = onEditGoals) {
                    Text(stringResource(R.string.today_edit_goals))
                }
            }
        }
    }
}

@Composable
private fun HighlightCard(routine: Routine) {
    val separator = stringResource(R.string.list_separator)
    val title = routine.active
        ?.ingredients
        ?.sorted()
        ?.map { stringResource(it.labelRes) }
        ?.joinToString(separator)
        ?: stringResource(R.string.today_rest_title)

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                stringResource(R.string.today_highlight),
                style = MaterialTheme.typography.labelMedium,
            )
            Text(title, style = MaterialTheme.typography.headlineSmall)
            Text(stringResource(routine.reason.messageRes))
        }
    }
}

@Composable
private fun RoutineSteps(state: TodayState, onDone: (Product, Boolean) -> Unit) {
    val steps = state.routine.steps
    if (steps.isEmpty()) {
        Text(stringResource(R.string.today_no_steps))
        return
    }
    Text(
        stringResource(
            R.string.today_progress,
            steps.count { it.id in state.doneIds },
            steps.size,
        ),
        style = MaterialTheme.typography.titleMedium,
    )
    steps.forEachIndexed { index, product ->
        val done = product.id in state.doneIds
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .toggleable(
                        value = done,
                        role = Role.Checkbox,
                        onValueChange = { onDone(product, it) },
                    )
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Checkbox(checked = done, onCheckedChange = null)
                Column {
                    Text(stringResource(R.string.step_label, index + 1, product.name))
                    Text(
                        stringResource(product.category.labelRes),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun Notes(routine: Routine) {
    if (routine.notes.isEmpty()) return
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.secondaryContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            routine.notes.forEach {
                Text(stringResource(it.messageRes), style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
