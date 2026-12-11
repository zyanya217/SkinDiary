package app.skindiary.ui.components

import android.graphics.ImageDecoder
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.skindiary.R
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private data class LoadResult(val bitmap: ImageBitmap?)

/** 3:4 顯示本機照片；ImageDecoder 會套用 EXIF 的旋轉和鏡像 */
@Composable
fun PhotoImage(file: File, maxWidthPx: Int, modifier: Modifier = Modifier) {
    val result by produceState<LoadResult?>(null, file, maxWidthPx) {
        value = withContext(Dispatchers.IO) {
            LoadResult(
                runCatching {
                    ImageDecoder.decodeBitmap(ImageDecoder.createSource(file)) { decoder, info, _ ->
                        val sample = info.size.width / maxWidthPx
                        decoder.setTargetSampleSize(sample.coerceAtLeast(1))
                    }.asImageBitmap()
                }.getOrNull(),
            )
        }
    }

    Box(
        modifier = modifier
            .aspectRatio(3f / 4f)
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer),
        contentAlignment = Alignment.Center,
    ) {
        val loaded = result ?: return@Box
        val bitmap = loaded.bitmap
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = stringResource(R.string.photo_description),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Text(
                stringResource(R.string.photo_missing),
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}
