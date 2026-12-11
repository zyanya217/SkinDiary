package app.skindiary.feature.diary

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import app.skindiary.ui.components.ScreenScaffold

@Composable
fun DiaryScreen() {
    ScreenScaffold(eyebrow = "skin diary", title = "跟上次的自己比") {
        Text("紀錄和前後對比會放在這裡。")
    }
}
