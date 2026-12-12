package app.skindiary.feature.diary

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.skindiary.data.profile.ProfileRepository
import app.skindiary.data.record.SkinAnalyzer
import app.skindiary.data.record.SkinRecordRepository
import app.skindiary.domain.AnalysisOutcome
import app.skindiary.domain.SkinFeeling
import app.skindiary.domain.Symptom
import app.skindiary.domain.shouldAskPause
import dagger.hilt.android.lifecycle.HiltViewModel
import java.io.File
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CameraState(
    /** 拍好、還沒儲存的照片 */
    val photo: File? = null,
    /** 連拍多出來的照片，只用來分析，不會留下 */
    val extraPhotos: List<File> = emptyList(),
    /** 拍完立刻分析；null 代表還沒分析完 */
    val analysis: AnalysisOutcome? = null,
    val isAnalyzing: Boolean = false,
    val feeling: SkinFeeling? = null,
    val symptoms: Set<Symptom> = emptySet(),
    val note: String = "",
    val isCapturing: Boolean = false,
    val captureFailed: Boolean = false,
    val isSaving: Boolean = false,
    val askPause: Boolean = false,
    val isFinished: Boolean = false,
)

@HiltViewModel
class CameraViewModel @Inject constructor(
    private val records: SkinRecordRepository,
    private val profiles: ProfileRepository,
    private val analyzer: SkinAnalyzer,
) : ViewModel() {
    private var analysisJob: Job? = null

    private val _state = MutableStateFlow(CameraState())
    val state: StateFlow<CameraState> = _state.asStateFlow()

    fun beginCapture() = _state.update { it.copy(isCapturing = true, captureFailed = false) }

    fun newShotFile(): File = records.newPendingFile()

    /** 連拍完成：中間那張當作顯示、儲存的照片，其他只用來分析 */
    fun onBurstCaptured(files: List<File>) {
        val shown = files[files.size / 2]
        val extras = files - shown
        _state.update {
            it.copy(
                photo = shown,
                extraPhotos = extras,
                isCapturing = false,
                analysis = null,
                isAnalyzing = true,
            )
        }
        analysisJob?.cancel()
        analysisJob = viewModelScope.launch {
            val outcome = analyzer.analyze(files)
            records.discard(extras)
            // 分析途中如果已經重拍，這份結果就作廢
            if (_state.value.photo == shown) {
                _state.update { it.copy(analysis = outcome, extraPhotos = emptyList(), isAnalyzing = false) }
            }
        }
    }

    fun onCaptureFailed(files: List<File> = emptyList()) {
        files.forEach { it.delete() }
        _state.update { it.copy(isCapturing = false, captureFailed = true) }
    }

    fun update(change: (CameraState) -> CameraState) = _state.update(change)

    fun retake() {
        analysisJob?.cancel()
        _state.value.photo?.delete()
        _state.value.extraPhotos.forEach { it.delete() }
        _state.value = CameraState()
    }

    fun save() {
        val form = _state.value
        val photo = form.photo ?: return
        val feeling = form.feeling ?: return
        val analysis = form.analysis ?: return
        if (form.isSaving) return
        _state.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            records.add(photo, feeling, form.symptoms, form.note, analysis)
            val ask = shouldAskPause(form.symptoms, profiles.profile.first(), LocalDate.now())
            _state.update { it.copy(askPause = ask, isFinished = !ask) }
        }
    }

    fun answerPause(pause: Boolean) {
        _state.update { it.copy(askPause = false) }
        viewModelScope.launch {
            if (pause) {
                val profile = profiles.profile.first()
                profiles.save(profile.copy(irritationDate = LocalDate.now()))
            }
            _state.update { it.copy(isFinished = true) }
        }
    }

    fun reset() {
        analysisJob?.cancel()
        _state.value = CameraState()
    }
}
