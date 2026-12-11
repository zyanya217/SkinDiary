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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.skindiary.domain.Category
import app.skindiary.domain.Ingredient
import app.skindiary.ui.components.ScreenScaffold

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
        eyebrow = if (viewModel.isEditing) "edit item" else "new item",
        title = if (viewModel.isEditing) "編輯保養品" else "新增保養品",
        modifier = Modifier.imePadding(),
    ) {
        TextButton(onClick = onDone) { Text("‹ 回保養櫃") }
        if (state.isLoading) return@ScreenScaffold

        OutlinedTextField(
            value = state.name,
            onValueChange = { value -> viewModel.update { it.copy(name = value) } },
            label = { Text("產品名稱") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )

        Text("類型", style = MaterialTheme.typography.titleMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Category.entries.forEach { category ->
                FilterChip(
                    selected = state.category == category,
                    onClick = { viewModel.update { it.copy(category = category) } },
                    label = { Text(category.label) },
                )
            }
        }

        Text("主要成分（可複選）", style = MaterialTheme.typography.titleMedium)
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
                    label = { Text(ingredient.label) },
                )
            }
        }

        if (state.hasSalicylic) {
            OutlinedTextField(
                value = state.salicylicPercent,
                onValueChange = { value -> viewModel.update { it.copy(salicylicPercent = value) } },
                label = { Text("水楊酸濃度 %（選填）") },
                isError = !state.isPercentValid,
                supportingText = if (state.isPercentValid) {
                    null
                } else {
                    { Text("請輸入 0 到 100 的數字") }
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        OutlinedTextField(
            value = state.otherIngredients,
            onValueChange = { value -> viewModel.update { it.copy(otherIngredients = value) } },
            label = { Text("其他成分（選填）") },
            modifier = Modifier.fillMaxWidth(),
        )

        DateField("保存期限", state.expiryDate) { date ->
            viewModel.update { it.copy(expiryDate = date) }
        }
        DateField("開封日期", state.openedDate) { date ->
            viewModel.update { it.copy(openedDate = date) }
        }

        Button(
            onClick = viewModel::save,
            enabled = state.canSave,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(if (viewModel.isEditing) "儲存" else "放進保養櫃")
        }
        if (viewModel.isEditing) {
            TextButton(onClick = { confirmDelete = true }, modifier = Modifier.fillMaxWidth()) {
                Text("刪除這瓶")
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("刪除這瓶？") },
            text = { Text("刪除後無法復原。") },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmDelete = false
                        viewModel.delete()
                    },
                ) { Text("刪除") }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("取消") }
            },
        )
    }
}
