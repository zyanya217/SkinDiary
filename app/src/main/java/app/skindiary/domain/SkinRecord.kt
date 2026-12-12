package app.skindiary.domain

import java.time.LocalDate
import java.time.LocalDateTime

enum class SkinFeeling {
    GOOD,
    NORMAL,
    BAD,
}

enum class Symptom {
    ACNE,
    REDNESS,
    DRY,
    OILY,
    STINGING,
}

data class SkinRecord(
    val id: Long = 0,
    val takenAt: LocalDateTime,
    /** 只存檔名，實際位置由資料層決定 */
    val photoFile: String,
    val feeling: SkinFeeling,
    val symptoms: Set<Symptom> = emptySet(),
    val note: String = "",
    /** null 代表沒有分數（舊紀錄、或這次沒分析成功） */
    val metrics: SkinMetrics? = null,
    val analysisIssue: AnalysisIssue? = null,
)

/** 回報刺痛，而且目前不在暫停期，才需要詢問 */
fun shouldAskPause(symptoms: Set<Symptom>, profile: SkinProfile, today: LocalDate): Boolean =
    Symptom.STINGING in symptoms && !profile.isIrritated(today)

/** 對比最多選兩張；選第三張時換掉最早選的那張 */
fun toggleCompare(selected: List<Long>, id: Long): List<Long> =
    if (id in selected) selected - id else (selected + id).takeLast(2)
