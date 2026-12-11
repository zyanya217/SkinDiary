package app.skindiary.feature.diary

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import app.skindiary.R
import app.skindiary.ui.components.ScreenScaffold

@Composable
fun CameraScreen() {
    ScreenScaffold(eyebrow = stringResource(R.string.eyebrow_camera), title = stringResource(R.string.title_camera)) {
        Text(stringResource(R.string.camera_placeholder))
    }
}
