package app.skindiary.feature.diary

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.skindiary.R
import app.skindiary.domain.Metric
import app.skindiary.domain.RadarData
import app.skindiary.domain.RadarHighlights
import app.skindiary.domain.radarHighlights
import app.skindiary.domain.SkinRecord
import app.skindiary.feature.shelf.toDisplayText
import app.skindiary.ui.components.PhotoImage
import app.skindiary.ui.components.RadarChart
import app.skindiary.ui.components.ScreenScaffold
import app.skindiary.ui.labelRes
import app.skindiary.ui.messageRes
import app.skindiary.ui.theme.RoseSoft
import app.skindiary.ui.theme.SageSoft

@Composable
fun DiaryScreen(onRetake: () -> Unit, viewModel: DiaryViewModel = hiltViewModel()) {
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
            current.radar?.let { radar ->
                item { Highlights(radarHighlights(radar)) }
                item { AdviceCard() }
            }
        }
        item {
            Button(
                onClick = onRetake,
                modifier = Modifier.fillMaxWidth().height(52.dp),
            ) {
                Text(stringResource(R.string.diary_retake), fontWeight = FontWeight.Bold)
            }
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
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (radar == null) {
                Text(stringResource(R.string.radar_empty), style = MaterialTheme.typography.bodySmall)
                return@Column
            }
            RadarChart(
                labels = Metric.entries.map { stringResource(it.labelRes) },
                values = Metric.entries.map { radar.values.getValue(it).toFloat() },
            )
            Text(
                stringResource(
                    R.string.radar_dates,
                    radar.baselineDate.toDisplayText(),
                    radar.latestDate.toDisplayText(),
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                stringResource(R.string.radar_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun Highlights(highlights: RadarHighlights) {
    if (highlights.best == null && highlights.weakest == null) return
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        highlights.best?.let {
            HighlightCard(
                title = stringResource(R.string.summary_best),
                metric = stringResource(it.labelRes),
                color = SageSoft,
                modifier = Modifier.weight(1f),
            )
        }
        highlights.weakest?.let {
            HighlightCard(
                title = stringResource(R.string.summary_weakest),
                metric = stringResource(it.labelRes),
                color = RoseSoft,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun HighlightCard(title: String, metric: String, color: Color, modifier: Modifier) {
    Surface(shape = RoundedCornerShape(16.dp), color = color, modifier = modifier) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(title, style = MaterialTheme.typography.bodySmall)
            Text(metric, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun AdviceCard() {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(stringResource(R.string.advice_title), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.advice_body), style = MaterialTheme.typography.bodyMedium)
        }
    }
}
