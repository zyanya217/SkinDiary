package app.skindiary.feature.diary

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.skindiary.data.record.BaselineRepository
import app.skindiary.data.record.SkinRecordRepository
import app.skindiary.domain.RadarData
import app.skindiary.domain.SkinRecord
import app.skindiary.domain.buildRadar
import app.skindiary.domain.pickBaseline
import app.skindiary.domain.toggleCompare
import dagger.hilt.android.lifecycle.HiltViewModel
import java.io.File
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DiaryState(
    /** 新的在前 */
    val records: List<SkinRecord>,
    val isSelecting: Boolean,
    val selected: List<Long>,
    val isComparing: Boolean,
    /** 實際使用的基準（指定的，或最早一筆有分數的） */
    val baselineId: Long?,
    val radar: RadarData?,
) {
    /** 舊的在前，對比時放左邊 */
    val compared: List<SkinRecord>
        get() = records.filter { it.id in selected }.sortedBy { it.takenAt }
}

private data class Selection(
    val isSelecting: Boolean = false,
    val selected: List<Long> = emptyList(),
    val isComparing: Boolean = false,
)

@HiltViewModel
class DiaryViewModel @Inject constructor(
    private val repository: SkinRecordRepository,
    private val baselineRepository: BaselineRepository,
) : ViewModel() {
    private val selection = MutableStateFlow(Selection())

    /** null 代表還在讀取 */
    val state: StateFlow<DiaryState?> = combine(
        repository.records,
        selection,
        baselineRepository.baselineId,
    ) { records, s, baselineId ->
        DiaryState(
            records = records,
            isSelecting = s.isSelecting,
            selected = s.selected,
            isComparing = s.isComparing,
            baselineId = pickBaseline(records, baselineId)?.id,
            radar = buildRadar(records, baselineId),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun photo(record: SkinRecord): File = repository.photo(record)

    fun startSelecting() = selection.update { Selection(isSelecting = true) }

    fun stopSelecting() = selection.update { Selection() }

    fun toggle(id: Long) =
        selection.update { it.copy(selected = toggleCompare(it.selected, id)) }

    fun compare() = selection.update { it.copy(isComparing = true) }

    fun closeCompare() = selection.update { it.copy(isComparing = false) }

    fun setBaseline(record: SkinRecord) {
        viewModelScope.launch { baselineRepository.set(record.id) }
    }

    fun delete(record: SkinRecord) {
        viewModelScope.launch { repository.delete(record) }
    }
}
