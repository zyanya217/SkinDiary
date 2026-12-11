package app.skindiary.feature.shelf

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.skindiary.domain.ExpiryStatus
import app.skindiary.domain.Product
import app.skindiary.domain.expiryStatus
import app.skindiary.domain.openedLabel
import app.skindiary.ui.components.ScreenScaffold
import app.skindiary.ui.theme.AmberSoft
import app.skindiary.ui.theme.RoseSoft
import app.skindiary.ui.theme.SageSoft
import java.time.LocalDate

@Composable
fun ShelfScreen(
    onAddProduct: () -> Unit,
    onEditProduct: (Long) -> Unit,
    viewModel: ShelfViewModel = hiltViewModel(),
) {
    val products by viewModel.products.collectAsStateWithLifecycle()
    val today = LocalDate.now()

    ScreenScaffold(eyebrow = "my shelf", title = "我的保養櫃") {
        Button(onClick = onAddProduct, modifier = Modifier.fillMaxWidth()) {
            Text("＋ 新增保養品")
        }
        val list = products ?: return@ScreenScaffold
        if (list.isEmpty()) {
            Text("還沒有保養品，先放一瓶進來吧。")
        }
        list.forEach { product ->
            ProductCard(product, today, onClick = { onEditProduct(product.id) })
        }
    }
}

@Composable
private fun ProductCard(product: Product, today: LocalDate, onClick: () -> Unit) {
    val status = expiryStatus(product.expiryDate, today)
    val info = listOfNotNull(
        product.category.label,
        product.expiryDate?.let { "期限 ${it.toDisplayText()}" },
        openedLabel(product.openedDate, today),
    ).joinToString("・")

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(product.name, style = MaterialTheme.typography.titleMedium)
                Text(
                    info,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            StatusBadge(status)
        }
    }
}

@Composable
private fun StatusBadge(status: ExpiryStatus) {
    val (text, color) = when (status) {
        ExpiryStatus.EXPIRED -> "已過期" to RoseSoft
        ExpiryStatus.EXPIRING_SOON -> "快到期" to AmberSoft
        ExpiryStatus.OK -> "使用中" to SageSoft
        ExpiryStatus.UNKNOWN -> return
    }
    Surface(shape = RoundedCornerShape(12.dp), color = color) {
        Text(
            text,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}
