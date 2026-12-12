package app.skindiary.feature.diary

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.skindiary.data.profile.ProfileRepository
import app.skindiary.data.record.SkinAnalyzer
import app.skindiary.data.record.SkinRecordRepository
import app.skindiary.domain.SkinFeeling
import app.skindiary.domain.Symptom
import app.skindiary.domain.shouldAskPause
import dagger.hilt.android.lifecycle.HiltViewModel
import java.io.File
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CameraState(
    /** 拍好、還沒儲存的照片 */
    val photo: File? = null,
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
    private val _state = MutableStateFlow(CameraState())
    val state: StateFlow<CameraState> = _state.asStateFlow()

    fun startCapture(): File {
        _state.update { it.copy(isCapturing = true, captureFailed = false) }
        return records.newPendingFile()
    }

    fun onCaptured(file: File) = _state.update { it.copy(photo = file, isCapturing = false) }

    fun onCaptureFailed() =
        _state.update { it.copy(isCapturing = false, captureFailed = true) }

    fun update(change: (CameraState) -> CameraState) = _state.update(change)

    fun retake() {
        _state.value.photo?.delete()
        _state.value = CameraState()
    }

    fun save() {
        val form = _state.value
        val photo = form.photo ?: return
        val feeling = form.feeling ?: return
        if (form.isSaving) return
        _state.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            val analysis = analyzer.analyze(photo)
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
        _state.value = CameraState()
    }
}
