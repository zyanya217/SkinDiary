package app.skindiary.data.record

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.util.Log
import app.skindiary.domain.AnalysisIssue
import app.skindiary.domain.AnalysisOutcome
import app.skindiary.domain.FacePatches
import app.skindiary.domain.PATCH_SIZE
import app.skindiary.domain.Patch
import app.skindiary.domain.analyzeSkin
import app.skindiary.domain.checkPose
import app.skindiary.domain.combineOutcomes
import app.skindiary.domain.eyeTiltDegrees
import com.google.mediapipe.framework.image.BitmapImageBuilder
import com.google.mediapipe.tasks.components.containers.NormalizedLandmark
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.vision.core.RunningMode
import com.google.mediapipe.tasks.vision.facelandmarker.FaceLandmarker
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException
import kotlin.math.hypot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** 在手機上用 MediaPipe 找臉部關鍵點，切出額頭、鼻子、兩頰，再交給 [analyzeSkin] */
class SkinAnalyzer @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    /** 連拍的每張各自分析，再取中位數合併成一筆 */
    suspend fun analyze(files: List<File>): AnalysisOutcome = withContext(Dispatchers.Default) {
        try {
            val landmarker = createLandmarker()
            try {
                combineOutcomes(files.map { run(landmarker, it) })
            } finally {
                landmarker.close()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "分析失敗", e)
            AnalysisOutcome(null, AnalysisIssue.FAILED)
        }
    }

    private fun createLandmarker(): FaceLandmarker {
        val options = FaceLandmarker.FaceLandmarkerOptions.builder()
            .setBaseOptions(BaseOptions.builder().setModelAssetPath(MODEL_ASSET).build())
            .setRunningMode(RunningMode.IMAGE)
            .setNumFaces(1)
            .build()
        return FaceLandmarker.createFromOptions(context, options)
    }

    private fun run(landmarker: FaceLandmarker, file: File): AnalysisOutcome {
        // ImageDecoder 會套用 EXIF 的旋轉和鏡像；軟體解碼才讀得到像素
        val decoded = ImageDecoder.decodeBitmap(ImageDecoder.createSource(file)) { decoder, info, _ ->
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            decoder.setTargetSampleSize((info.size.width / MAX_WIDTH).coerceAtLeast(1))
        }
        val face = landmarker.detect(BitmapImageBuilder(decoded).build()).faceLandmarks().firstOrNull()
            ?: return AnalysisOutcome(null, AnalysisIssue.NO_FACE)

        // 兩眼外眼角：量歪斜和距離
        val eyeA = face[EYE_OUTER_A]
        val eyeB = face[EYE_OUTER_B]
        val dx = (eyeB.x() - eyeA.x()) * decoded.width.toDouble()
        val dy = (eyeB.y() - eyeA.y()) * decoded.height.toDouble()
        val eyeDistance = hypot(dx, dy)
        val tilt = eyeTiltDegrees(0.0, 0.0, dx, dy)
        val ratio = eyeDistance / decoded.width
        Log.d(TAG, "${file.name} 歪斜 $tilt 度，眼距比例 $ratio")
        checkPose(tilt, ratio)?.let { return AnalysisOutcome(null, it) }

        // 縮放到兩眼距離固定，不同拍攝距離的照片才能比
        val scale = EYE_DISTANCE_PX / eyeDistance
        val bitmap = Bitmap.createScaledBitmap(
            decoded,
            (decoded.width * scale).toInt().coerceAtLeast(1),
            (decoded.height * scale).toInt().coerceAtLeast(1),
            true,
        )

        val patches = buildPatches(
            forehead = patch(bitmap, face, FOREHEAD),
            nose = patch(bitmap, face, NOSE),
            leftCheek = patch(bitmap, face, LEFT_CHEEK),
            rightCheek = patch(bitmap, face, RIGHT_CHEEK),
        ) ?: return AnalysisOutcome(null, AnalysisIssue.NO_FACE)
        return analyzeSkin(patches)
    }

    private fun buildPatches(
        forehead: Patch?,
        nose: Patch?,
        leftCheek: Patch?,
        rightCheek: Patch?,
    ): FacePatches? {
        if (forehead == null || nose == null || leftCheek == null || rightCheek == null) return null
        return FacePatches(forehead, nose, leftCheek, rightCheek)
    }

    /** 取關鍵點的外框，向內縮一點避開邊緣，縮放成固定大小 */
    private fun patch(bitmap: Bitmap, face: List<NormalizedLandmark>, ids: IntArray): Patch? {
        val xs = ids.map { face[it].x() * bitmap.width }
        val ys = ids.map { face[it].y() * bitmap.height }
        val width = xs.max() - xs.min()
        val height = ys.max() - ys.min()
        val left = (xs.min() + width * SHRINK).toInt()
        val top = (ys.min() + height * SHRINK).toInt()
        val right = (xs.max() - width * SHRINK).toInt()
        val bottom = (ys.max() - height * SHRINK).toInt()
        if (left < 0 || top < 0 || right > bitmap.width || bottom > bitmap.height) return null
        if (right - left < MIN_SIDE || bottom - top < MIN_SIDE) return null

        val crop = Bitmap.createBitmap(bitmap, left, top, right - left, bottom - top)
        val scaled = Bitmap.createScaledBitmap(crop, PATCH_SIZE, PATCH_SIZE, true)
        val pixels = IntArray(PATCH_SIZE * PATCH_SIZE)
        scaled.getPixels(pixels, 0, PATCH_SIZE, 0, 0, PATCH_SIZE, PATCH_SIZE)
        return Patch(PATCH_SIZE, PATCH_SIZE, pixels)
    }

    private companion object {
        const val MODEL_ASSET = "face_landmarker.task"
        const val MAX_WIDTH = 1080
        const val SHRINK = 0.15
        const val MIN_SIDE = 8
        const val TAG = "SkinAnalyzer"
        const val EYE_DISTANCE_PX = 300.0

        // 兩眼外眼角
        const val EYE_OUTER_A = 33
        const val EYE_OUTER_B = 263

        // 臉部網格關鍵點編號（左右臉成對：123↔352、50↔280、205↔425、187↔411、207↔427）
        val FOREHEAD = intArrayOf(67, 109, 10, 338, 297, 107, 336, 9)
        val NOSE = intArrayOf(6, 48, 278, 4)
        val LEFT_CHEEK = intArrayOf(123, 50, 205, 187, 207)
        val RIGHT_CHEEK = intArrayOf(352, 280, 425, 411, 427)
    }
}
