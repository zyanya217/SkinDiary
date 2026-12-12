package app.skindiary.data.record

import androidx.room.Entity
import androidx.room.PrimaryKey
import app.skindiary.domain.AnalysisIssue
import app.skindiary.domain.SkinFeeling
import app.skindiary.domain.SkinMetrics
import app.skindiary.domain.SkinRecord
import app.skindiary.domain.Symptom
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

@Entity(tableName = "skin_record")
data class SkinRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val takenAt: Long,
    val photoFile: String,
    val feeling: String,
    /** enum 名稱用逗號串起來 */
    val symptoms: String,
    val note: String,
    // 舊紀錄沒有分析，這些欄位是 null
    val redness: Double? = null,
    val oiliness: Double? = null,
    val dullness: Double? = null,
    val blemishes: Double? = null,
    val roughness: Double? = null,
    val analysisIssue: String? = null,
)

fun SkinRecordEntity.toDomain() = SkinRecord(
    id = id,
    takenAt = LocalDateTime.ofInstant(Instant.ofEpochMilli(takenAt), ZoneId.systemDefault()),
    photoFile = photoFile,
    feeling = SkinFeeling.entries.firstOrNull { it.name == feeling } ?: SkinFeeling.NORMAL,
    symptoms = symptoms.split(",")
        .mapNotNull { key -> Symptom.entries.firstOrNull { it.name == key } }
        .toSet(),
    note = note,
    metrics = if (redness != null && oiliness != null && dullness != null &&
        blemishes != null && roughness != null
    ) {
        SkinMetrics(redness, oiliness, dullness, blemishes, roughness)
    } else {
        null
    },
    analysisIssue = AnalysisIssue.entries.firstOrNull { it.name == analysisIssue },
)

fun SkinRecord.toEntity() = SkinRecordEntity(
    id = id,
    takenAt = takenAt.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(),
    photoFile = photoFile,
    feeling = feeling.name,
    symptoms = symptoms.joinToString(",") { it.name },
    note = note,
    redness = metrics?.redness,
    oiliness = metrics?.oiliness,
    dullness = metrics?.dullness,
    blemishes = metrics?.blemishes,
    roughness = metrics?.roughness,
    analysisIssue = analysisIssue?.name,
)
