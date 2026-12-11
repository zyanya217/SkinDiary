package app.skindiary.feature.diary

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import app.skindiary.R
import app.skindiary.ui.components.ScreenScaffold

@Composable
fun DiaryScreen() {
    ScreenScaffold(eyebrow = stringResource(R.string.eyebrow_diary), title = stringResource(R.string.title_diary)) {
        Text(stringResource(R.string.diary_placeholder))
    }
}
