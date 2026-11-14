package me.timeto.shared.db

import app.cash.sqldelight.coroutines.asFlow
import dbsq.TaskSq
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonPrimitive
import me.timeto.shared.TextFeatures
import me.timeto.shared.TimerTimeParser
import me.timeto.shared.UnixTime
import me.timeto.shared.backups.Backupable__Holder
import me.timeto.shared.backups.Backupable__Item
import me.timeto.shared.getInt
import me.timeto.shared.getIntOrNull
import me.timeto.shared.getString
import me.timeto.shared.getStringOrNull
import me.timeto.shared.launchExIo
import me.timeto.shared.textFeatures
import me.timeto.shared.time
import me.timeto.shared.toJsonArray
import me.timeto.shared.UiException
import me.timeto.shared.TaskUi
import kotlin.math.max

data class TaskDb(
    val id: Int,
    val text: String,
    val scheduled_date: Int? = null,
    val project_id: String? = null,
) : Backupable__Item {

    companion object : Backupable__Holder {
        fun anyChangeFlow(): Flow<*> = db.taskQueries.anyChange().asFlow()

        suspend fun selectAsc(): List<TaskDb> = dbIo {
            db.taskQueries.selectAsc().asList { toDb() }
        }

        fun selectAscFlow(): Flow<List<TaskDb>> =
            db.taskQueries.selectAsc().asListFlow { toDb() }

        suspend fun selectByIdOrNull(id: Int): TaskDb? = dbIo {
            db.taskQueries.selectById(id).executeAsOneOrNull()?.toDb()
        }

        suspend fun insertWithValidation(
            text: String,
            scheduledDate: Int? = UnixTime().localDay,
            projectId: String? = null,
        ): Int = dbIo {
            db.transactionWithResult {
                insertWithValidation_transactionRequired(text, scheduledDate, projectId)
            }
        }

        fun insertWithValidation_transactionRequired(
            text: String,
            scheduledDate: Int? = UnixTime().localDay,
            projectId: String? = null,
        ): Int {
            val newId = max(
                time(),
                db.taskQueries.selectDesc(limit = 1).executeAsOneOrNull()?.id?.plus(1) ?: 0,
            )
            db.taskQueries.insert(
                id = newId,
                text = validateText(text),
                scheduled_date = scheduledDate,
                project_id = projectId,
            )
            return newId
        }

        private fun validateText(textToValidate: String): String {
            var textFeatures = textToValidate.textFeatures()
            val timeParser = TimerTimeParser.parse(textFeatures.textNoFeatures)
            if (timeParser != null) {
                textFeatures = textFeatures.copy(
                    timerType = TextFeatures.TimerType.Timer(seconds = timeParser.seconds),
                    textNoFeatures = textFeatures.textNoFeatures.replace(timeParser.match, ""),
                )
            }
            val validatedText = textFeatures.textWithFeatures()
            if (validatedText.isEmpty()) throw UiException("Empty text")
            return validatedText
        }

        override fun backupable__getAll(): List<Backupable__Item> =
            db.taskQueries.selectAsc().asList { toDb() }

        override fun backupable__restore(json: JsonElement) {
            val j = json.jsonArray
            if (j[1].jsonPrimitive.isString) {
                db.taskQueries.insert(
                    id = j.getInt(0),
                    text = j.getString(1),
                    scheduled_date = j.getIntOrNull(2),
                    project_id = j.getStringOrNull(3),
                )
            } else {
                val folderId = j.getInt(1)
                val oldScheduledDate = j.getIntOrNull(3)
                val migratedDate = oldScheduledDate ?: when (folderId) {
                    1 -> UnixTime().localDay
                    4 -> UnixTime().localDay + 1
                    else -> null
                }
                db.taskQueries.insert(
                    id = j.getInt(0),
                    text = j.getString(2),
                    scheduled_date = migratedDate,
                    project_id = null,
                )
            }
        }
    }

    val isToday: Boolean
        get() = scheduled_date == UnixTime().localDay

    val isTomorrow: Boolean
        get() = scheduled_date == UnixTime().localDay + 1

    val isSomeday: Boolean
        get() = scheduled_date == null

    fun toUi() = TaskUi(this)

    suspend fun startInterval(
        tfTimerType: TextFeatures.TimerType,
        activityDb: ActivityDb,
    ): Unit = dbIo {
        db.transaction {
            val intervalDb = IntervalDb.insertWithValidation__needTransaction(
                activityDb = activityDb,
                note = text.textFeatures().copy(timerType = tfTimerType).textWithFeatures(),
                taskId = id,
                projectId = project_id,
            )
            TaskTagDb.copyTaskTagsToInterval__needTransaction(id, intervalDb.id)
        }
    }

    suspend fun startTimer(
        seconds: Int,
        activityDb: ActivityDb,
    ): Unit = startInterval(
        tfTimerType = TextFeatures.TimerType.Timer(seconds = seconds),
        activityDb = activityDb,
    )

    fun startIntervalForUi(
        ifJustStarted: () -> Unit,
        ifTimerNeeded: () -> Unit,
    ) {
        val tf: TextFeatures = text.textFeatures()
        val activityDb: ActivityDb? = tf.activityDb
        val tfTimerType: TextFeatures.TimerType? = tf.timerType
        if (activityDb != null) {
            launchExIo {
                startInterval(
                    tfTimerType = tfTimerType ?: TextFeatures.TimerType.Stopwatch(startSeconds = 0),
                    activityDb = activityDb,
                )
                ifJustStarted()
            }
            return
        }
        ifTimerNeeded()
    }

    suspend fun updateTextWithValidation(newText: String): Unit = dbIo {
        db.taskQueries.updateTextById(id = id, text = validateText(newText))
    }

    suspend fun updateScheduledDate(newDate: Int?): Unit = dbIo {
        db.taskQueries.updateScheduledDateById(id = id, scheduled_date = newDate)
    }

    suspend fun updateProject(newProjectId: String?): Unit = dbIo {
        db.taskQueries.updateProjectById(project_id = newProjectId, id = id)
    }

    suspend fun delete(): Unit = dbIo {
        db.taskQueries.deleteById(id)
    }

    override fun backupable__getId(): String = id.toString()

    override fun backupable__backup(): JsonElement = listOf(
        id, text, scheduled_date, project_id,
    ).toJsonArray()

    override fun backupable__update(json: JsonElement) {
        val j = json.jsonArray
        db.taskQueries.updateById(
            id = j.getInt(0),
            text = j.getString(1),
            scheduled_date = j.getIntOrNull(2),
            project_id = j.getStringOrNull(3),
        )
    }

    override fun backupable__delete() {
        db.taskQueries.deleteById(id)
    }
}

private fun TaskSq.toDb() = TaskDb(
    id = id,
    text = text,
    scheduled_date = scheduled_date,
    project_id = project_id,
)
