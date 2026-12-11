package app.skindiary.feature.goals

import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import app.skindiary.ui.components.ScreenScaffold

@Composable
fun GoalsScreen(onDone: () -> Unit) {
    ScreenScaffold(eyebrow = "about your skin", title = "想讓肌膚變得怎樣？") {
        Text("問卷選項會放在這裡。")
        Button(onClick = onDone) {
            Text("完成")
        }
    }
}
