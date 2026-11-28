package io.github.luffy016.roottoreal.data

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.Serializable

// Definitions live as the original RTR files on disk (one dir per version); only progress is in tables,
// keyed by stable author ids so roadmap updates never rewrite it (03-architecture §5.1).

@Serializable
@Entity(tableName = "roadmap_version", indices = [Index("externalId")])
data class RoadmapVersionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val externalId: String,
    val version: String,
    val title: String,
    val dir: String,
    val importedAt: Long,
)

@Serializable
@Entity(
    tableName = "enrollment",
    foreignKeys = [ForeignKey(RoadmapVersionEntity::class, ["id"], ["versionId"], onDelete = ForeignKey.RESTRICT)],
    indices = [Index("versionId")],
)
data class EnrollmentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val versionId: Long,
    val startDate: String,
    val joinDay: Int,
    val zoneId: String,
    val dayStartMin: Int,
    val status: String, // active | archived
    val lastClosedDate: String?,
    val createdAt: Long,
)

@Serializable
@Entity(
    tableName = "task_progress", primaryKeys = ["enrollmentId", "instanceKey"],
    foreignKeys = [ForeignKey(EnrollmentEntity::class, ["id"], ["enrollmentId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("enrollmentId", "assignedDate")],
)
data class TaskProgressEntity(
    val enrollmentId: Long,
    val instanceKey: String,
    val taskKey: String,
    val originDay: Int,
    val assignedDate: String,
    val state: String,
    val carryCount: Int,
    val checked: String = "", // checklist item ids, comma-separated
    val updatedAt: Long,
)

/** Append-only audit of every state change (TSK-04). */
@Serializable
@Entity(
    tableName = "task_event",
    foreignKeys = [ForeignKey(EnrollmentEntity::class, ["id"], ["enrollmentId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("enrollmentId")],
)
data class TaskEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val enrollmentId: Long,
    val instanceKey: String,
    val toState: String,
    val cause: String, // user | closing
    val at: Long,
    val logicalDate: String,
)

@Serializable
@Entity(
    tableName = "day_record", primaryKeys = ["enrollmentId", "logicalDate"],
    foreignKeys = [ForeignKey(EnrollmentEntity::class, ["id"], ["enrollmentId"], onDelete = ForeignKey.CASCADE)],
)
data class DayRecordEntity(
    val enrollmentId: Long,
    val logicalDate: String,
    val day: Int?,
    val result: String,
    val requiredDone: Int,
    val requiredTotal: Int,
    val score: Int,
)

@Serializable
@Entity(
    tableName = "answer_attempt",
    foreignKeys = [ForeignKey(EnrollmentEntity::class, ["id"], ["enrollmentId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("enrollmentId", "cardKey")],
)
data class AttemptEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val enrollmentId: Long,
    val cardKey: String, // question id, or id~r for the reverse card
    val response: String,
    val grade: String,
    val correct: Boolean,
    val scheduling: Boolean,
    val responseMs: Long,
    val at: Long,
    val logicalDate: String,
)

/** Separate append-only row so attempts stay immutable (05-engine-flows §5.2). */
@Serializable
@Entity(
    tableName = "answer_override",
    foreignKeys = [ForeignKey(AttemptEntity::class, ["id"], ["attemptId"], onDelete = ForeignKey.CASCADE)],
)
data class OverrideEntity(@PrimaryKey val attemptId: Long, val at: Long)

/** Immutable XP ledger; UNIQUE sourceKey makes duplicate awards impossible (CH-02). */
@Serializable
@Entity(
    tableName = "xp_transaction",
    foreignKeys = [ForeignKey(EnrollmentEntity::class, ["id"], ["enrollmentId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("sourceKey", unique = true), Index("reversesId", unique = true), Index("enrollmentId", "logicalDate")],
)
data class XpEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val enrollmentId: Long,
    val sourceKey: String,
    val amount: Int,
    val reason: String,
    val reversesId: Long?,
    val at: Long,
    val logicalDate: String,
)

data class Accuracy(val answered: Int, val correct: Int)

@Dao
interface RtrDao {
    @Insert suspend fun insertVersion(v: RoadmapVersionEntity): Long
    @Query("SELECT * FROM roadmap_version WHERE id = :id") suspend fun version(id: Long): RoadmapVersionEntity?

    @Insert suspend fun insertEnrollment(e: EnrollmentEntity): Long
    @Query("UPDATE enrollment SET status = 'archived' WHERE status = 'active'") suspend fun archiveActive()
    @Query("SELECT * FROM enrollment WHERE status = 'active' LIMIT 1") fun activeFlow(): Flow<EnrollmentEntity?>
    @Query("SELECT * FROM enrollment WHERE status = 'active' LIMIT 1") suspend fun active(): EnrollmentEntity?
    @Query("UPDATE enrollment SET lastClosedDate = :date WHERE id = :id") suspend fun setLastClosed(id: Long, date: String)

    @Query("SELECT * FROM task_progress WHERE enrollmentId = :e") suspend fun progress(e: Long): List<TaskProgressEntity>
    @Query("SELECT * FROM task_progress WHERE enrollmentId = :e") fun progressFlow(e: Long): Flow<List<TaskProgressEntity>>
    @Upsert suspend fun upsertProgress(rows: List<TaskProgressEntity>)
    @Insert suspend fun insertEvents(rows: List<TaskEventEntity>)

    @Upsert suspend fun upsertDay(r: DayRecordEntity)
    @Query("SELECT * FROM day_record WHERE enrollmentId = :e ORDER BY logicalDate") fun daysFlow(e: Long): Flow<List<DayRecordEntity>>

    @Insert suspend fun insertAttempt(a: AttemptEntity): Long
    @Query("SELECT * FROM answer_attempt WHERE enrollmentId = :e ORDER BY at, id") suspend fun attempts(e: Long): List<AttemptEntity>
    @Query("SELECT * FROM answer_attempt WHERE enrollmentId = :e ORDER BY at, id") fun attemptsFlow(e: Long): Flow<List<AttemptEntity>>
    @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun insertOverride(o: OverrideEntity)
    @Query("SELECT attemptId FROM answer_override o JOIN answer_attempt a ON a.id = o.attemptId WHERE a.enrollmentId = :e")
    fun overridesFlow(e: Long): Flow<List<Long>>
    @Query("SELECT attemptId FROM answer_override o JOIN answer_attempt a ON a.id = o.attemptId WHERE a.enrollmentId = :e")
    suspend fun overrides(e: Long): List<Long>

    @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun insertXp(x: XpEntity): Long

    // ---- roadmap update ----
    @Query("UPDATE enrollment SET versionId = :versionId WHERE id = :id") suspend fun setVersion(id: Long, versionId: Long)
    /** Re-keys progress for a renamed task; routine instances keep their @day suffix. */
    @Query("UPDATE task_progress SET taskKey = :new, instanceKey = :new || substr(instanceKey, length(:old) + 1) WHERE enrollmentId = :e AND taskKey = :old")
    suspend fun rekey(e: Long, old: String, new: String)

    // ---- export / restore: whole tables ----
    @Query("SELECT * FROM roadmap_version") suspend fun allVersions(): List<RoadmapVersionEntity>
    @Query("SELECT * FROM enrollment") suspend fun allEnrollments(): List<EnrollmentEntity>
    @Query("SELECT * FROM task_progress") suspend fun allProgress(): List<TaskProgressEntity>
    @Query("SELECT * FROM task_event") suspend fun allEvents(): List<TaskEventEntity>
    @Query("SELECT * FROM day_record") suspend fun allDays(): List<DayRecordEntity>
    @Query("SELECT * FROM answer_attempt") suspend fun allAttempts(): List<AttemptEntity>
    @Query("SELECT * FROM answer_override") suspend fun allOverrides(): List<OverrideEntity>
    @Query("SELECT * FROM xp_transaction") suspend fun allXp(): List<XpEntity>
    @Insert suspend fun putVersions(r: List<RoadmapVersionEntity>)
    @Insert suspend fun putEnrollments(r: List<EnrollmentEntity>)
    @Insert suspend fun putProgress(r: List<TaskProgressEntity>)
    @Insert suspend fun putEvents(r: List<TaskEventEntity>)
    @Insert suspend fun putDays(r: List<DayRecordEntity>)
    @Insert suspend fun putAttempts(r: List<AttemptEntity>)
    @Insert suspend fun putOverrides(r: List<OverrideEntity>)
    @Insert suspend fun putXp(r: List<XpEntity>)
    @Query("DELETE FROM xp_transaction") suspend fun wipeXp()
    @Query("DELETE FROM answer_override") suspend fun wipeOverrides()
    @Query("DELETE FROM answer_attempt") suspend fun wipeAttempts()
    @Query("DELETE FROM day_record") suspend fun wipeDays()
    @Query("DELETE FROM task_event") suspend fun wipeEvents()
    @Query("DELETE FROM task_progress") suspend fun wipeProgress()
    @Query("DELETE FROM enrollment") suspend fun wipeEnrollments()
    @Query("DELETE FROM roadmap_version") suspend fun wipeVersions()
    @Query("SELECT * FROM xp_transaction WHERE sourceKey LIKE :prefix || '%'") suspend fun xpByPrefix(prefix: String): List<XpEntity>
    @Query("SELECT COALESCE(SUM(amount), 0) FROM xp_transaction WHERE logicalDate = :date AND sourceKey LIKE :prefix || '%'")
    suspend fun xpOn(date: String, prefix: String): Int
    @Query("SELECT * FROM xp_transaction ORDER BY at") fun xpFlow(): Flow<List<XpEntity>>
}

@Database(
    entities = [RoadmapVersionEntity::class, EnrollmentEntity::class, TaskProgressEntity::class, TaskEventEntity::class,
        DayRecordEntity::class, AttemptEntity::class, OverrideEntity::class, XpEntity::class],
    version = 1,
    exportSchema = true,
)
abstract class RtrDb : RoomDatabase() {
    abstract fun dao(): RtrDao
}
