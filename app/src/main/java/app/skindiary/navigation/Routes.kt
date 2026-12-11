package app.skindiary.navigation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import app.skindiary.R

object Routes {
    const val TODAY = "today"
    const val CAMERA = "camera"
    const val DIARY = "diary"
    const val SHELF = "shelf"
    const val GOALS = "goals"

    /** productId = 0 代表新增 */
    const val ARG_PRODUCT_ID = "productId"
    const val PRODUCT_FORM = "shelf/form?$ARG_PRODUCT_ID={$ARG_PRODUCT_ID}"

    fun productForm(productId: Long = 0L) = "shelf/form?$ARG_PRODUCT_ID=$productId"
}

enum class Tab(
    val route: String,
    @StringRes val label: Int,
    @DrawableRes val icon: Int,
) {
    Today(Routes.TODAY, R.string.tab_today, R.drawable.ic_today),
    Camera(Routes.CAMERA, R.string.tab_camera, R.drawable.ic_camera),
    Diary(Routes.DIARY, R.string.tab_diary, R.drawable.ic_diary),
    Shelf(Routes.SHELF, R.string.tab_shelf, R.drawable.ic_shelf),
}
