package app.skindiary.feature.diary

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import app.skindiary.ui.components.ScreenScaffold

@Composable
fun CameraScreen() {
    ScreenScaffold(eyebrow = "daily photo", title = "今天的素顏") {
        Text("相機會放在這裡。")
    }
}
