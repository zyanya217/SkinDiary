package app.skindiary.feature.goals

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.skindiary.data.profile.ProfileRepository
import app.skindiary.domain.Goal
import app.skindiary.domain.SkinProfile
import app.skindiary.domain.SkinType
import app.skindiary.domain.nextIrritationDate
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class GoalsFormState(
    val goals: Set<Goal> = emptySet(),
    val skinType: SkinType? = null,
    val pregnantOrNursing: Boolean = false,
    val onDermMedication: Boolean = false,
    val isIrritated: Boolean = false,
    val isLoading: Boolean = true,
    val isFinished: Boolean = false,
) {
    val hasNoConcern: Boolean
        get() = !pregnantOrNursing && !onDermMedication && !isIrritated

    val canSave: Boolean get() = !isLoading && skinType != null
}

@HiltViewModel
class GoalsViewModel @Inject constructor(
    private val repository: ProfileRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(GoalsFormState())
    val state: StateFlow<GoalsFormState> = _state.asStateFlow()

    private var saved = SkinProfile()
    private var isSubmitting = false

    init {
        viewModelScope.launch {
            saved = repository.profile.first()
            _state.value = GoalsFormState(
                goals = saved.goals,
                skinType = saved.skinType,
                pregnantOrNursing = saved.pregnantOrNursing,
                onDermMedication = saved.onDermMedication,
                isIrritated = saved.isIrritated(LocalDate.now()),
                isLoading = false,
            )
        }
    }

    fun update(change: (GoalsFormState) -> GoalsFormState) = _state.update(change)

    fun save() {
        val form = _state.value
        if (!form.canSave || isSubmitting) return
        isSubmitting = true
        viewModelScope.launch {
            repository.save(
                SkinProfile(
                    goals = form.goals,
                    skinType = form.skinType,
                    pregnantOrNursing = form.pregnantOrNursing,
                    onDermMedication = form.onDermMedication,
                    irritationDate = nextIrritationDate(saved, form.isIrritated, LocalDate.now()),
                ),
            )
            _state.update { it.copy(isFinished = true) }
        }
    }
}
