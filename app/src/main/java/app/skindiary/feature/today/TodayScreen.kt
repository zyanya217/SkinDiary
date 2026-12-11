package app.skindiary.feature.today

import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import app.skindiary.ui.components.ScreenScaffold

@Composable
fun TodayScreen(onEditGoals: () -> Unit) {
    ScreenScaffold(eyebrow = "tonight's care", title = "今晚，溫柔一點") {
        Text("今晚的保養清單會放在這裡。")
        Button(onClick = onEditGoals) {
            Text("填寫膚況問卷")
        }
    }
}
