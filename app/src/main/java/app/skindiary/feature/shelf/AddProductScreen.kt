package app.skindiary.feature.shelf

import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import app.skindiary.ui.components.ScreenScaffold

@Composable
fun AddProductScreen(onDone: () -> Unit) {
    ScreenScaffold(eyebrow = "new item", title = "新增保養品") {
        Text("輸入表單會放在這裡。")
        Button(onClick = onDone) {
            Text("返回保養櫃")
        }
    }
}
