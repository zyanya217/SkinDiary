package app.skindiary.feature.shelf

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.skindiary.data.product.BarcodeLookupClient
import app.skindiary.data.product.LookupResult
import app.skindiary.data.product.ProductRepository
import app.skindiary.domain.Category
import app.skindiary.domain.Ingredient
import app.skindiary.domain.Product
import app.skindiary.navigation.Routes
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class LookupStatus { IDLE, LOADING, FILLED, NOT_FOUND, ERROR, SCAN_FAILED }

data class ProductFormState(
    val name: String = "",
    val category: Category = Category.SERUM,
    val ingredients: Set<Ingredient> = emptySet(),
    val otherIngredients: String = "",
    val salicylicPercent: String = "",
    val expiryDate: LocalDate? = null,
    val openedDate: LocalDate? = null,
    val lookup: LookupStatus = LookupStatus.IDLE,
    val isLoading: Boolean = false,
    val isFinished: Boolean = false,
) {
    val hasSalicylic: Boolean get() = Ingredient.SALICYLIC in ingredients

    val isPercentValid: Boolean
        get() = !hasSalicylic ||
            salicylicPercent.isBlank() ||
            salicylicPercent.toDoubleOrNull()?.let { it > 0 && it <= 100 } == true

    val canSave: Boolean get() = !isLoading && name.isNotBlank() && isPercentValid
}

@HiltViewModel
class ProductFormViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: ProductRepository,
    private val barcodeLookup: BarcodeLookupClient,
) : ViewModel() {
    private val productId: Long = savedStateHandle[Routes.ARG_PRODUCT_ID] ?: 0L
    val isEditing: Boolean = productId != 0L

    private val _state = MutableStateFlow(ProductFormState(isLoading = isEditing))
    val state: StateFlow<ProductFormState> = _state.asStateFlow()

    private var isSubmitting = false

    init {
        if (isEditing) {
            viewModelScope.launch {
                val product = repository.find(productId)
                _state.value = product?.toFormState() ?: ProductFormState(isFinished = true)
            }
        }
    }

    /** 掃到條碼：查到就填入名稱、類別、成分，日期不動；查不到就維持手動輸入 */
    fun onBarcodeScanned(barcode: String?) {
        if (barcode.isNullOrBlank()) {
            _state.update { it.copy(lookup = LookupStatus.SCAN_FAILED) }
            return
        }
        _state.update { it.copy(lookup = LookupStatus.LOADING) }
        viewModelScope.launch {
            when (val result = barcodeLookup.lookup(barcode)) {
                is LookupResult.Found -> _state.update {
                    val guess = result.guess
                    it.copy(
                        name = guess.name,
                        category = guess.category ?: it.category,
                        ingredients = guess.ingredients,
                        otherIngredients = guess.otherIngredients,
                        salicylicPercent = "",
                        lookup = LookupStatus.FILLED,
                    )
                }
                LookupResult.NotFound -> _state.update { it.copy(lookup = LookupStatus.NOT_FOUND) }
                LookupResult.NetworkError -> _state.update { it.copy(lookup = LookupStatus.ERROR) }
            }
        }
    }

    fun onScanFailed() = _state.update { it.copy(lookup = LookupStatus.SCAN_FAILED) }

    fun update(change: (ProductFormState) -> ProductFormState) = _state.update(change)

    fun save() {
        val form = _state.value
        if (!form.canSave || isSubmitting) return
        isSubmitting = true
        viewModelScope.launch {
            repository.save(
                Product(
                    id = productId,
                    name = form.name.trim(),
                    category = form.category,
                    ingredients = form.ingredients,
                    otherIngredients = form.otherIngredients.trim(),
                    salicylicPercent = form.salicylicPercent.toDoubleOrNull()
                        .takeIf { form.hasSalicylic },
                    expiryDate = form.expiryDate,
                    openedDate = form.openedDate,
                ),
            )
            _state.update { it.copy(isFinished = true) }
        }
    }

    fun delete() {
        if (!isEditing || isSubmitting) return
        isSubmitting = true
        viewModelScope.launch {
            repository.delete(productId)
            _state.update { it.copy(isFinished = true) }
        }
    }

    private fun Product.toFormState() = ProductFormState(
        name = name,
        category = category,
        ingredients = ingredients,
        otherIngredients = otherIngredients,
        salicylicPercent = salicylicPercent?.toString()?.removeSuffix(".0").orEmpty(),
        expiryDate = expiryDate,
        openedDate = openedDate,
    )
}
