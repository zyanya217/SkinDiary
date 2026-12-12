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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.skindiary.R
import app.skindiary.domain.ExpiryStatus
import app.skindiary.domain.OpenedDuration
import app.skindiary.domain.Product
import app.skindiary.domain.expiryStatus
import app.skindiary.domain.openedDuration
import app.skindiary.ui.components.ScreenScaffold
import app.skindiary.ui.labelRes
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

    ScreenScaffold(
        eyebrow = stringResource(R.string.eyebrow_shelf),
        title = stringResource(R.string.title_shelf),
    ) {
        Button(onClick = onAddProduct, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.shelf_add))
        }
        val list = products ?: return@ScreenScaffold
        if (list.any { it.expiryDate != null }) NotificationPermissionCard()
        if (list.isEmpty()) {
            Text(stringResource(R.string.shelf_empty))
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
        stringResource(product.category.labelRes),
        product.expiryDate?.let { stringResource(R.string.shelf_expiry, it.toDisplayText()) },
        openedDuration(product.openedDate, today)?.let { openedText(it) },
    ).joinToString(stringResource(R.string.info_separator))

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
private fun openedText(duration: OpenedDuration): String = when (duration) {
    is OpenedDuration.Months -> stringResource(R.string.shelf_opened_months, duration.count)
    is OpenedDuration.Days -> stringResource(R.string.shelf_opened_days, duration.count)
}

@Composable
private fun StatusBadge(status: ExpiryStatus) {
    val (textRes, color) = when (status) {
        ExpiryStatus.EXPIRED -> R.string.status_expired to RoseSoft
        ExpiryStatus.EXPIRING_SOON -> R.string.status_expiring_soon to AmberSoft
        ExpiryStatus.OK -> R.string.status_in_use to SageSoft
        ExpiryStatus.UNKNOWN -> return
    }
    Surface(shape = RoundedCornerShape(12.dp), color = color) {
        Text(
            stringResource(textRes),
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}
