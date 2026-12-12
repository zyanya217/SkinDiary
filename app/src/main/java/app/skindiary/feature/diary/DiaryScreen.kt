package app.skindiary.feature.diary

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.skindiary.R
import app.skindiary.domain.Metric
import app.skindiary.domain.RadarData
import app.skindiary.domain.SkinRecord
import app.skindiary.feature.shelf.toDisplayText
import app.skindiary.ui.components.PhotoImage
import app.skindiary.ui.components.RadarChart
import app.skindiary.ui.components.ScreenScaffold
import app.skindiary.ui.labelRes
import app.skindiary.ui.messageRes

@Composable
fun DiaryScreen(viewModel: DiaryViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var deleting by remember { mutableStateOf<SkinRecord?>(null) }
    val current = state

    if (current != null && current.isComparing && current.compared.size == 2) {
        CompareView(current.compared, viewModel)
        return
    }

    BackHandler(enabled = current?.isSelecting == true, onBack = viewModel::stopSelecting)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Column {
                Text(
                    stringResource(R.string.eyebrow_diary),
                    color = MaterialTheme.colorScheme.primary,
                    fontFamily = FontFamily.Serif,
                    fontStyle = FontStyle.Italic,
                )
                Text(
                    stringResource(R.string.title_diary),
                    style = MaterialTheme.typography.headlineSmall,
                )
            }
        }
        if (current == null) return@LazyColumn

        if (current.records.isNotEmpty()) {
            item { RadarSection(current.radar) }
        }

        if (current.records.isEmpty()) {
            item { Text(stringResource(R.string.diary_empty)) }
        } else if (current.records.size >= 2) {
            item {
                if (current.isSelecting) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = viewModel::compare, enabled = current.selected.size == 2) {
                            Text(stringResource(R.string.compare_show, current.selected.size))
                        }
                        TextButton(onClick = viewModel::stopSelecting) {
                            Text(stringResource(R.string.cancel))
                        }
                    }
                } else {
                    Button(onClick = viewModel::startSelecting) {
                        Text(stringResource(R.string.compare_start))
                    }
                }
            }
        }

        items(current.records, key = { it.id }) { record ->
            val selected = current.isSelecting && record.id in current.selected
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = if (selected) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainer
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .clickable(enabled = current.isSelecting) { viewModel.toggle(record.id) }
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    PhotoImage(
                        viewModel.photo(record),
                        maxWidthPx = 360,
                        modifier = Modifier.width(96.dp),
                    )
                    Column(Modifier.weight(1f)) {
                        RecordText(record)
                        if (record.id == current.baselineId) {
                            Text(
                                stringResource(R.string.baseline_tag),
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        if (selected) Text(stringResource(R.string.compare_selected))
                        if (!current.isSelecting) {
                            if (record.metrics != null && record.id != current.baselineId) {
                                TextButton(onClick = { viewModel.setBaseline(record) }) {
                                    Text(stringResource(R.string.baseline_set))
                                }
                            }
                            TextButton(onClick = { deleting = record }) {
                                Text(stringResource(R.string.delete))
                            }
                        }
                    }
                }
            }
        }
    }

    deleting?.let { record ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text(stringResource(R.string.record_delete_title)) },
            text = { Text(stringResource(R.string.record_delete_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.delete(record)
                        deleting = null
                    },
                ) { Text(stringResource(R.string.delete)) }
            },
            dismissButton = {
                TextButton(onClick = { deleting = null }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
}

@Composable
private fun CompareView(records: List<SkinRecord>, viewModel: DiaryViewModel) {
    BackHandler(onBack = viewModel::closeCompare)

    ScreenScaffold(
        eyebrow = stringResource(R.string.eyebrow_diary),
        title = stringResource(R.string.compare_title),
    ) {
        TextButton(onClick = viewModel::closeCompare) {
            Text(stringResource(R.string.compare_back))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            records.forEach { record ->
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    PhotoImage(
                        viewModel.photo(record),
                        maxWidthPx = 720,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    RecordText(record)
                }
            }
        }
    }
}

@Composable
private fun RecordText(record: SkinRecord) {
    val separator = stringResource(R.string.list_separator)
    Text(
        record.takenAt.toLocalDate().toDisplayText(),
        style = MaterialTheme.typography.titleMedium,
    )
    Text(stringResource(record.feeling.labelRes))
    if (record.symptoms.isNotEmpty()) {
        val names = record.symptoms.sorted().map { stringResource(it.labelRes) }
        Text(names.joinToString(separator), style = MaterialTheme.typography.bodySmall)
    }
    if (record.note.isNotEmpty()) {
        Text(record.note, style = MaterialTheme.typography.bodySmall)
    }
    record.metrics?.let {
        Text(
            stringResource(
                R.string.record_metrics,
                it.redness,
                it.oiliness * 100,
                it.dullness,
                it.blemishes * 100,
                it.roughness,
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    record.analysisIssue?.let {
        Text(
            stringResource(it.messageRes),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun RadarSection(radar: RadarData?) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.radar_title), style = MaterialTheme.typography.titleMedium)
        if (radar == null) {
            Text(stringResource(R.string.radar_empty), style = MaterialTheme.typography.bodySmall)
            return
        }
        Text(
            stringResource(
                R.string.radar_dates,
                radar.baselineDate.toDisplayText(),
                radar.latestDate.toDisplayText(),
            ),
            style = MaterialTheme.typography.bodySmall,
        )
        RadarChart(
            labels = Metric.entries.map { stringResource(it.labelRes) },
            values = Metric.entries.map { radar.values.getValue(it).toFloat() },
        )
        Text(
            stringResource(R.string.radar_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
