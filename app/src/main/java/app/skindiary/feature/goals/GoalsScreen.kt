package app.skindiary.feature.goals

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.FlowRowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.skindiary.R
import app.skindiary.domain.Goal
import app.skindiary.domain.SkinType
import app.skindiary.ui.components.ScreenScaffold
import app.skindiary.ui.labelRes

@Composable
fun GoalsScreen(
    onDone: () -> Unit,
    viewModel: GoalsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(state.isFinished) {
        if (state.isFinished) onDone()
    }

    ScreenScaffold(
        eyebrow = stringResource(R.string.eyebrow_goals),
        title = stringResource(R.string.title_goals),
    ) {
        TextButton(onClick = onDone) { Text(stringResource(R.string.back_to_today)) }
        if (state.isLoading) return@ScreenScaffold

        ChipGroup(stringResource(R.string.goals_section_goals)) {
            Goal.entries.forEach { goal ->
                val selected = goal in state.goals
                Chip(stringResource(goal.labelRes), selected) {
                    viewModel.update {
                        it.copy(goals = if (selected) it.goals - goal else it.goals + goal)
                    }
                }
            }
        }

        ChipGroup(stringResource(R.string.goals_section_skin_type)) {
            SkinType.entries.forEach { type ->
                Chip(stringResource(type.labelRes), state.skinType == type) {
                    viewModel.update { it.copy(skinType = type) }
                }
            }
        }

        ChipGroup(stringResource(R.string.goals_section_status)) {
            Chip(stringResource(R.string.status_pregnant), state.pregnantOrNursing) {
                viewModel.update { it.copy(pregnantOrNursing = !it.pregnantOrNursing) }
            }
            Chip(stringResource(R.string.status_medication), state.onDermMedication) {
                viewModel.update { it.copy(onDermMedication = !it.onDermMedication) }
            }
            Chip(stringResource(R.string.status_irritated), state.isIrritated) {
                viewModel.update { it.copy(isIrritated = !it.isIrritated) }
            }
            Chip(stringResource(R.string.status_none), state.hasNoConcern) {
                viewModel.update {
                    it.copy(
                        pregnantOrNursing = false,
                        onDermMedication = false,
                        isIrritated = false,
                    )
                }
            }
        }
        Text(
            stringResource(R.string.goals_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Button(
            onClick = viewModel::save,
            enabled = state.canSave,
            modifier = Modifier.fillMaxWidth(),
        ) {
            val action = if (state.skinType == null) R.string.goals_pick_skin_type else R.string.done
            Text(stringResource(action))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChipGroup(title: String, content: @Composable FlowRowScope.() -> Unit) {
    Text(title, style = MaterialTheme.typography.titleMedium)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), content = content)
}

@Composable
private fun Chip(label: String, selected: Boolean, onClick: () -> Unit) {
    FilterChip(selected = selected, onClick = onClick, label = { Text(label) })
}
