package app.skindiary.data.record

import app.skindiary.domain.AnalysisOutcome
import app.skindiary.domain.SkinFeeling
import app.skindiary.domain.SkinRecord
import app.skindiary.domain.Symptom
import java.io.File
import java.time.LocalDateTime
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class SkinRecordRepository @Inject constructor(
    private val dao: SkinRecordDao,
    private val photoStore: PhotoStore,
) {
    val records: Flow<List<SkinRecord>> =
        dao.observeAll().map { list -> list.map { it.toDomain() } }

    fun photo(record: SkinRecord): File = photoStore.photo(record.photoFile)

    fun newPendingFile(): File = photoStore.newPendingFile()

    suspend fun add(
        pending: File,
        feeling: SkinFeeling,
        symptoms: Set<Symptom>,
        note: String,
        analysis: AnalysisOutcome,
    ) {
        val name = withContext(Dispatchers.IO) { photoStore.keep(pending) }
        dao.insert(
            SkinRecord(
                takenAt = LocalDateTime.now(),
                photoFile = name,
                feeling = feeling,
                symptoms = symptoms,
                note = note.trim(),
                metrics = analysis.metrics,
                analysisIssue = analysis.issue,
            ).toEntity(),
        )
    }

    /** 連拍多出來的照片，分析完就丟掉 */
    suspend fun discard(files: List<File>) {
        withContext(Dispatchers.IO) { files.forEach { it.delete() } }
    }

    suspend fun delete(record: SkinRecord) {
        dao.delete(record.id)
        withContext(Dispatchers.IO) { photoStore.delete(record.photoFile) }
    }
}
