package app.skindiary.feature.shelf

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.skindiary.R
import app.skindiary.domain.Category
import app.skindiary.domain.Ingredient
import app.skindiary.ui.components.ScreenScaffold
import app.skindiary.ui.labelRes

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProductFormScreen(
    onDone: () -> Unit,
    viewModel: ProductFormViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var confirmDelete by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(state.isFinished) {
        if (state.isFinished) onDone()
    }

    ScreenScaffold(
        eyebrow = stringResource(
            if (viewModel.isEditing) R.string.eyebrow_edit_product else R.string.eyebrow_new_product,
        ),
        title = stringResource(
            if (viewModel.isEditing) R.string.title_edit_product else R.string.title_new_product,
        ),
        modifier = Modifier.imePadding(),
    ) {
        TextButton(onClick = onDone) { Text(stringResource(R.string.back_to_shelf)) }
        if (state.isLoading) return@ScreenScaffold

        OutlinedTextField(
            value = state.name,
            onValueChange = { value -> viewModel.update { it.copy(name = value) } },
            label = { Text(stringResource(R.string.product_name)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )

        Text(stringResource(R.string.product_category), style = MaterialTheme.typography.titleMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Category.entries.forEach { category ->
                FilterChip(
                    selected = state.category == category,
                    onClick = { viewModel.update { it.copy(category = category) } },
                    label = { Text(stringResource(category.labelRes)) },
                )
            }
        }

        Text(stringResource(R.string.product_ingredients), style = MaterialTheme.typography.titleMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Ingredient.entries.forEach { ingredient ->
                val selected = ingredient in state.ingredients
                FilterChip(
                    selected = selected,
                    onClick = {
                        viewModel.update {
                            it.copy(
                                ingredients = if (selected) {
                                    it.ingredients - ingredient
                                } else {
                                    it.ingredients + ingredient
                                },
                            )
                        }
                    },
                    label = { Text(stringResource(ingredient.labelRes)) },
                )
            }
        }

        if (state.hasSalicylic) {
            OutlinedTextField(
                value = state.salicylicPercent,
                onValueChange = { value -> viewModel.update { it.copy(salicylicPercent = value) } },
                label = { Text(stringResource(R.string.product_salicylic_percent)) },
                isError = !state.isPercentValid,
                supportingText = if (state.isPercentValid) {
                    null
                } else {
                    { Text(stringResource(R.string.product_percent_error)) }
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        OutlinedTextField(
            value = state.otherIngredients,
            onValueChange = { value -> viewModel.update { it.copy(otherIngredients = value) } },
            label = { Text(stringResource(R.string.product_other_ingredients)) },
            modifier = Modifier.fillMaxWidth(),
        )

        DateField(stringResource(R.string.product_expiry_date), state.expiryDate) { date ->
            viewModel.update { it.copy(expiryDate = date) }
        }
        DateField(stringResource(R.string.product_opened_date), state.openedDate) { date ->
            viewModel.update { it.copy(openedDate = date) }
        }

        Button(
            onClick = viewModel::save,
            enabled = state.canSave,
            modifier = Modifier.fillMaxWidth(),
        ) {
            val action = if (viewModel.isEditing) R.string.save else R.string.product_add_to_shelf
            Text(stringResource(action))
        }
        if (viewModel.isEditing) {
            TextButton(onClick = { confirmDelete = true }, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.product_delete))
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(stringResource(R.string.product_delete_title)) },
            text = { Text(stringResource(R.string.product_delete_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmDelete = false
                        viewModel.delete()
                    },
                ) { Text(stringResource(R.string.delete)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
}
