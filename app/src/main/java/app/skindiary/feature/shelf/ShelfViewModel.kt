package app.skindiary.feature.shelf

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.skindiary.data.product.ProductRepository
import app.skindiary.domain.Product
import app.skindiary.domain.sortedByExpiry
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

@HiltViewModel
class ShelfViewModel @Inject constructor(
    repository: ProductRepository,
) : ViewModel() {
    /** null 代表還在讀取 */
    val products: StateFlow<List<Product>?> = repository.products
        .map { it.sortedByExpiry() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}
