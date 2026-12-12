package app.skindiary.feature.diary

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.view.CameraController
import androidx.camera.view.LifecycleCameraController
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.skindiary.R
import app.skindiary.domain.SkinFeeling
import app.skindiary.domain.Symptom
import app.skindiary.ui.components.PhotoImage
import app.skindiary.ui.components.ScreenScaffold
import app.skindiary.ui.labelRes
import java.io.File

@Composable
fun CameraScreen(
    onSaved: () -> Unit,
    viewModel: CameraViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(state.isFinished) {
        if (state.isFinished) {
            viewModel.reset()
            onSaved()
        }
    }

    ScreenScaffold(
        eyebrow = stringResource(R.string.eyebrow_camera),
        title = stringResource(R.string.title_camera),
    ) {
        val photo = state.photo
        if (photo == null) {
            CapturePanel(state, viewModel)
        } else {
            RecordForm(photo, state, viewModel)
        }
    }

    if (state.askPause) {
        AlertDialog(
            onDismissRequest = { viewModel.answerPause(false) },
            title = { Text(stringResource(R.string.pause_title)) },
            text = { Text(stringResource(R.string.pause_message)) },
            confirmButton = {
                TextButton(onClick = { viewModel.answerPause(true) }) {
                    Text(stringResource(R.string.pause_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.answerPause(false) }) {
                    Text(stringResource(R.string.pause_dismiss))
                }
            },
        )
    }
}

@Composable
private fun CapturePanel(state: CameraState, viewModel: CameraViewModel) {
    val context = LocalContext.current
    var granted by remember { mutableStateOf(false) }
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted = it }

    // 使用者可能從系統設定開啟權限後回來
    LifecycleResumeEffect(Unit) {
        granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED
        onPauseOrDispose { }
    }

    if (!granted) {
        Text(stringResource(R.string.camera_permission_message))
        Button(onClick = { launcher.launch(Manifest.permission.CAMERA) }) {
            Text(stringResource(R.string.camera_permission_allow))
        }
        TextButton(
            onClick = {
                context.startActivity(
                    Intent(
                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.fromParts("package", context.packageName, null),
                    ),
                )
            },
        ) {
            Text(stringResource(R.string.camera_permission_settings))
        }
        return
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    val cameraController = remember {
        LifecycleCameraController(context).apply {
            setEnabledUseCases(CameraController.IMAGE_CAPTURE)
            cameraSelector = CameraSelector.DEFAULT_FRONT_CAMERA
        }
    }
    DisposableEffect(lifecycleOwner, cameraController) {
        cameraController.bindToLifecycle(lifecycleOwner)
        onDispose { cameraController.unbind() }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(3f / 4f)
            .clip(RoundedCornerShape(24.dp)),
    ) {
        AndroidView(
            factory = {
                PreviewView(it).apply {
                    implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                    controller = cameraController
                }
            },
            modifier = Modifier.fillMaxSize(),
        )
        // 臉部對位框
        Canvas(Modifier.fillMaxSize()) {
            val oval = Size(size.width * 0.68f, size.height * 0.72f)
            val guideColor = Color.White.copy(alpha = 0.8f)
            val stroke = Stroke(width = 2.dp.toPx())
            drawOval(
                color = guideColor,
                topLeft = Offset((size.width - oval.width) / 2, (size.height - oval.height) / 2),
                size = oval,
                style = stroke,
            )
            // 眼睛圈：左右各一個
            val eyeRadius = size.width * EYE_RADIUS
            for (side in listOf(-1f, 1f)) {
                drawCircle(
                    color = guideColor,
                    radius = eyeRadius,
                    center = Offset(size.width * (0.5f + side * EYE_OFFSET), size.height * EYE_Y),
                    style = stroke,
                )
            }
            // 嘴巴圈
            val mouth = Size(size.width * MOUTH_WIDTH, size.height * MOUTH_HEIGHT)
            drawOval(
                color = guideColor,
                topLeft = Offset((size.width - mouth.width) / 2, size.height * MOUTH_Y - mouth.height / 2),
                size = mouth,
                style = stroke,
            )
        }
    }
    Text(stringResource(R.string.camera_tip), style = MaterialTheme.typography.bodySmall)
    if (state.captureFailed) {
        Text(
            stringResource(R.string.camera_failed),
            color = MaterialTheme.colorScheme.error,
        )
    }
    Button(
        enabled = !state.isCapturing,
        modifier = Modifier.fillMaxWidth(),
        onClick = {
            viewModel.beginCapture()
            takeBurst(cameraController, context, viewModel, emptyList())
        },
    ) {
        Text(
            stringResource(
                if (state.isCapturing) R.string.camera_capturing else R.string.camera_capture,
            ),
        )
    }
}

/** 連拍 [BURST_SIZE] 張，一張拍完才拍下一張；任何一張失敗就整組丟掉 */
private fun takeBurst(
    cameraController: LifecycleCameraController,
    context: Context,
    viewModel: CameraViewModel,
    taken: List<File>,
) {
    val file = viewModel.newShotFile()
    val options = ImageCapture.OutputFileOptions.Builder(file)
        // 前鏡頭存成和預覽一樣的鏡像
        .setMetadata(ImageCapture.Metadata().apply { isReversedHorizontal = true })
        .build()
    val callback = object : ImageCapture.OnImageSavedCallback {
        override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
            val all = taken + file
            if (all.size >= BURST_SIZE) {
                viewModel.onBurstCaptured(all)
            } else {
                takeBurst(cameraController, context, viewModel, all)
            }
        }

        override fun onError(exception: ImageCaptureException) {
            viewModel.onCaptureFailed(taken + file)
        }
    }
    try {
        cameraController.takePicture(options, ContextCompat.getMainExecutor(context), callback)
    } catch (e: IllegalStateException) {
        // 相機還沒準備好
        viewModel.onCaptureFailed(taken + file)
    }
}

private const val BURST_SIZE = 3

// 對位圈的位置（占預覽寬／高的比例），是估計值，要實機看過再調
private const val EYE_RADIUS = 0.055f
private const val EYE_OFFSET = 0.16f
private const val EYE_Y = 0.44f
private const val MOUTH_WIDTH = 0.22f
private const val MOUTH_HEIGHT = 0.06f
private const val MOUTH_Y = 0.68f

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RecordForm(photo: File, state: CameraState, viewModel: CameraViewModel) {
    PhotoImage(photo, maxWidthPx = 1080, modifier = Modifier.fillMaxWidth())

    Text(stringResource(R.string.record_feeling), style = MaterialTheme.typography.titleMedium)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        SkinFeeling.entries.forEach { feeling ->
            FilterChip(
                selected = state.feeling == feeling,
                onClick = { viewModel.update { it.copy(feeling = feeling) } },
                label = { Text(stringResource(feeling.labelRes)) },
            )
        }
    }

    Text(stringResource(R.string.record_symptoms), style = MaterialTheme.typography.titleMedium)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Symptom.entries.forEach { symptom ->
            val selected = symptom in state.symptoms
            FilterChip(
                selected = selected,
                onClick = {
                    viewModel.update {
                        it.copy(
                            symptoms = if (selected) it.symptoms - symptom else it.symptoms + symptom,
                        )
                    }
                },
                label = { Text(stringResource(symptom.labelRes)) },
            )
        }
    }

    OutlinedTextField(
        value = state.note,
        onValueChange = { text -> viewModel.update { it.copy(note = text) } },
        label = { Text(stringResource(R.string.record_note)) },
        modifier = Modifier.fillMaxWidth(),
    )

    Button(
        onClick = viewModel::save,
        enabled = state.feeling != null && !state.isSaving,
        modifier = Modifier.fillMaxWidth(),
    ) {
        val action = when {
            state.isSaving -> R.string.record_analyzing
            state.feeling == null -> R.string.record_pick_feeling
            else -> R.string.save
        }
        Text(stringResource(action))
    }
    TextButton(onClick = viewModel::retake, enabled = !state.isSaving) {
        Text(stringResource(R.string.camera_retake))
    }
}
