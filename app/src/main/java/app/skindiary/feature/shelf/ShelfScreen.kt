package app.skindiary.feature.shelf

import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import app.skindiary.ui.components.ScreenScaffold

@Composable
fun ShelfScreen(onAddProduct: () -> Unit) {
    ScreenScaffold(eyebrow = "my shelf", title = "我的保養櫃") {
        Text("保養品清單會放在這裡。")
        Button(onClick = onAddProduct) {
            Text("新增保養品")
        }
    }
}
