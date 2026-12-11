package app.skindiary.feature.today

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.skindiary.data.product.ProductRepository
import app.skindiary.data.profile.ProfileRepository
import app.skindiary.data.routine.UsageLogRepository
import app.skindiary.domain.Product
import app.skindiary.domain.Routine
import app.skindiary.domain.SkinProfile
import app.skindiary.domain.buildRoutine
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class TodayState(
    val profile: SkinProfile,
    val routine: Routine,
    val doneIds: Set<Long>,
    val hasProducts: Boolean,
)

@HiltViewModel
class TodayViewModel @Inject constructor(
    profileRepository: ProfileRepository,
    productRepository: ProductRepository,
    private val logRepository: UsageLogRepository,
) : ViewModel() {
    private val today = MutableStateFlow(LocalDate.now())

    /** null 代表還在讀取 */
    val state: StateFlow<TodayState?> = combine(
        profileRepository.profile,
        productRepository.products,
        logRepository.logs,
        today,
    ) { profile, products, logs, date ->
        TodayState(
            profile = profile,
            routine = buildRoutine(profile, products, logs, date),
            doneIds = logs.filter { it.date == date }.map { it.productId }.toSet(),
            hasProducts = products.isNotEmpty(),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** 回到畫面時更新日期，避免跨日後還停在昨天 */
    fun refreshDate() {
        today.value = LocalDate.now()
    }

    fun setDone(product: Product, done: Boolean) {
        viewModelScope.launch {
            logRepository.setUsed(product, today.value, done)
        }
    }
}
