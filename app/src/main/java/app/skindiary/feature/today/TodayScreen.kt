package app.skindiary.feature.today

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.skindiary.R
import app.skindiary.domain.Product
import app.skindiary.domain.Routine
import app.skindiary.ui.components.ScreenScaffold
import app.skindiary.ui.labelRes
import app.skindiary.ui.messageRes
import app.skindiary.ui.theme.RoseSoft
import app.skindiary.ui.theme.Sage
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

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

    val datePattern = stringResource(R.string.today_date_pattern)
    // 狀態更新（含跨日後回到畫面）時重新取日期
    val dateText = remember(state, datePattern) {
        LocalDate.now().format(DateTimeFormatter.ofPattern(datePattern, Locale.TRADITIONAL_CHINESE))
    }

    ScreenScaffold(
        eyebrow = stringResource(R.string.eyebrow_today),
        title = stringResource(R.string.title_today),
        subtitle = dateText,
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
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom,
    ) {
        Text(
            stringResource(R.string.today_steps_title),
            style = MaterialTheme.typography.titleMedium,
        )
        Text(
            stringResource(
                R.string.today_progress,
                steps.count { it.id in state.doneIds },
                steps.size,
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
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
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .background(if (done) Sage else RoseSoft, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (done) "✓" else (index + 1).toString(),
                        fontSize = 13.sp,
                        color = if (done) Color.White else MaterialTheme.colorScheme.onSurface,
                    )
                }
                Column {
                    Text(product.name, fontWeight = FontWeight.Medium)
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
