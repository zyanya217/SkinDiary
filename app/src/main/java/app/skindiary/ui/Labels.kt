package app.skindiary.ui

import androidx.annotation.StringRes
import app.skindiary.R
import app.skindiary.domain.Category
import app.skindiary.domain.Goal
import app.skindiary.domain.AnalysisIssue
import app.skindiary.domain.CheckItem
import app.skindiary.domain.CheckState
import app.skindiary.domain.Ingredient
import app.skindiary.domain.Metric
import app.skindiary.domain.RoutineNote
import app.skindiary.domain.RoutineReason
import app.skindiary.domain.SkinFeeling
import app.skindiary.domain.SkinType
import app.skindiary.domain.Symptom

@get:StringRes
val Category.labelRes: Int
    get() = when (this) {
        Category.CLEANSER -> R.string.category_cleanser
        Category.TONER -> R.string.category_toner
        Category.SERUM -> R.string.category_serum
        Category.CREAM -> R.string.category_cream
        Category.SUNSCREEN -> R.string.category_sunscreen
        Category.OTHER -> R.string.category_other
    }

@get:StringRes
val Ingredient.labelRes: Int
    get() = when (this) {
        Ingredient.SALICYLIC -> R.string.ingredient_salicylic
        Ingredient.MANDELIC -> R.string.ingredient_mandelic
        Ingredient.GLYCOLIC -> R.string.ingredient_glycolic
        Ingredient.LACTIC -> R.string.ingredient_lactic
        Ingredient.RETINOID -> R.string.ingredient_retinoid
        Ingredient.BENZOYL_PEROXIDE -> R.string.ingredient_benzoyl_peroxide
        Ingredient.HYDROQUINONE -> R.string.ingredient_hydroquinone
    }

@get:StringRes
val Goal.labelRes: Int
    get() = when (this) {
        Goal.BLACKHEADS -> R.string.goal_blackheads
        Goal.ACNE -> R.string.goal_acne
        Goal.PORES -> R.string.goal_pores
        Goal.DULLNESS -> R.string.goal_dullness
        Goal.REDNESS -> R.string.goal_redness
        Goal.FINE_LINES -> R.string.goal_fine_lines
        Goal.HYDRATION -> R.string.goal_hydration
    }

@get:StringRes
val SkinType.labelRes: Int
    get() = when (this) {
        SkinType.DRY -> R.string.skin_type_dry
        SkinType.OILY -> R.string.skin_type_oily
        SkinType.COMBINATION -> R.string.skin_type_combination
        SkinType.NORMAL -> R.string.skin_type_normal
        SkinType.SENSITIVE -> R.string.skin_type_sensitive
    }

@get:StringRes
val RoutineReason.messageRes: Int
    get() = when (this) {
        RoutineReason.ACID -> R.string.reason_acid
        RoutineReason.RETINOID -> R.string.reason_retinoid
        RoutineReason.PAUSE_PREGNANT -> R.string.reason_pause_pregnant
        RoutineReason.PAUSE_MEDICATION -> R.string.reason_pause_medication
        RoutineReason.PAUSE_IRRITATED -> R.string.reason_pause_irritated
        RoutineReason.REST -> R.string.reason_rest
        RoutineReason.NO_ACTIVE_PRODUCT -> R.string.reason_no_active_product
    }

@get:StringRes
val RoutineNote.messageRes: Int
    get() = when (this) {
        RoutineNote.PATCH_TEST -> R.string.note_patch_test
        RoutineNote.SKIP_IF_BROKEN_SKIN -> R.string.note_skip_if_broken_skin
        RoutineNote.SUNSCREEN -> R.string.note_sunscreen
        RoutineNote.NOT_AUTO_SCHEDULED -> R.string.note_not_auto_scheduled
        RoutineNote.EXPIRED_SKIPPED -> R.string.note_expired_skipped
        RoutineNote.NO_CLEANSER -> R.string.note_no_cleanser
    }

@get:StringRes
val SkinFeeling.labelRes: Int
    get() = when (this) {
        SkinFeeling.GOOD -> R.string.feeling_good
        SkinFeeling.NORMAL -> R.string.feeling_normal
        SkinFeeling.BAD -> R.string.feeling_bad
    }

@get:StringRes
val Symptom.labelRes: Int
    get() = when (this) {
        Symptom.ACNE -> R.string.symptom_acne
        Symptom.REDNESS -> R.string.symptom_redness
        Symptom.DRY -> R.string.symptom_dry
        Symptom.OILY -> R.string.symptom_oily
        Symptom.STINGING -> R.string.symptom_stinging
    }

@get:StringRes
val Metric.labelRes: Int
    get() = when (this) {
        Metric.REDNESS -> R.string.metric_redness
        Metric.OILINESS -> R.string.metric_oiliness
        Metric.DULLNESS -> R.string.metric_dullness
        Metric.BLEMISHES -> R.string.metric_blemishes
        Metric.ROUGHNESS -> R.string.metric_roughness
    }

@StringRes
fun checkLabelRes(item: CheckItem, state: CheckState): Int = when (item) {
    CheckItem.LIGHT -> when (state) {
        CheckState.PASS -> R.string.check_light_ok
        CheckState.FAIL -> R.string.check_light_bad
        CheckState.UNKNOWN -> R.string.check_light_unknown
    }
    CheckItem.ANGLE -> when (state) {
        CheckState.PASS -> R.string.check_angle_ok
        CheckState.FAIL -> R.string.check_angle_bad
        CheckState.UNKNOWN -> R.string.check_angle_unknown
    }
    CheckItem.DISTANCE -> when (state) {
        CheckState.PASS -> R.string.check_distance_ok
        CheckState.FAIL -> R.string.check_distance_bad
        CheckState.UNKNOWN -> R.string.check_distance_unknown
    }
}

@get:StringRes
val AnalysisIssue.messageRes: Int
    get() = when (this) {
        AnalysisIssue.NO_FACE -> R.string.issue_no_face
        AnalysisIssue.TOO_DARK -> R.string.issue_too_dark
        AnalysisIssue.TOO_BRIGHT -> R.string.issue_too_bright
        AnalysisIssue.UNEVEN_LIGHT -> R.string.issue_uneven_light
        AnalysisIssue.TILTED -> R.string.issue_tilted
        AnalysisIssue.FACE_TOO_FAR -> R.string.issue_too_far
        AnalysisIssue.FACE_TOO_CLOSE -> R.string.issue_too_close
        AnalysisIssue.FAILED -> R.string.issue_failed
    }
