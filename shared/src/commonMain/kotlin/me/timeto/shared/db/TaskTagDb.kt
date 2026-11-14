package me.timeto.shared.db

import dbsq.TaskTagSq
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.jsonArray
import me.timeto.shared.TextFeatures
import me.timeto.shared.backups.Backupable__Holder
import me.timeto.shared.backups.Backupable__Item
import me.timeto.shared.getIntOrNull
import me.timeto.shared.getString
import me.timeto.shared.getStringOrNull
import me.timeto.shared.textFeatures
import me.timeto.shared.toJsonArray
import me.timeto.shared.UiException
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

data class TaskTagDb(
    val id: String,
    val task_id: Int?,
    val interval_id: Int?,
    val tag: String,
) : Backupable__Item {

    companion object : Backupable__Holder {
        suspend fun selectAll(): List<TaskTagDb> = dbIo {
            db.taskTagQueries.selectAll().executeAsList().map { it.toDb() }
        }

        suspend fun selectForTask(taskId: Int): List<String> = dbIo {
            db.taskTagQueries.selectByTaskId(taskId).executeAsList().map { it.tag }
        }

        suspend fun selectForInterval(intervalId: Int): List<String> = dbIo {
            db.taskTagQueries.selectByIntervalId(intervalId).executeAsList().map { it.tag }
        }

        suspend fun replaceTaskTags(taskId: Int, tags: List<String>) = dbIo {
            db.transaction { replaceTaskTags__needTransaction(taskId, tags) }
        }

        suspend fun replaceIntervalTags(intervalId: Int, tags: List<String>) = dbIo {
            db.transaction { replaceIntervalTags__needTransaction(intervalId, tags) }
        }

        suspend fun migrateLegacyTextTags() = dbIo {
            db.transaction { migrateLegacyTextTags__needTransaction() }
        }

        fun copyTaskTagsToInterval__needTransaction(taskId: Int, intervalId: Int) {
            db.taskTagQueries.selectByTaskId(taskId).executeAsList().forEach { row ->
                insertTag(taskId = null, intervalId = intervalId, tag = row.tag)
            }
        }

        fun copyTaskTagsToTask__needTransaction(sourceTaskId: Int, destinationTaskId: Int) {
            db.taskTagQueries.selectByTaskId(sourceTaskId).executeAsList().forEach { row ->
                insertTag(taskId = destinationTaskId, intervalId = null, tag = row.tag)
            }
        }

        fun migrateLegacyTextTags__needTransaction() {
            db.taskQueries.selectAsc().executeAsList().forEach { task ->
                val features = task.text.textFeatures()
                if (features.tags.isEmpty()) return@forEach
                replaceTaskTags__needTransaction(task.id, features.tags)
                db.taskQueries.updateTextById(
                    id = task.id,
                    text = features.copy(tags = emptyList()).textWithFeatures(),
                )
            }

            db.intervalQueries.selectAsc(Int.MAX_VALUE.toLong()).executeAsList().forEach { interval ->
                val note = interval.note ?: return@forEach
                val features = note.textFeatures()
                if (features.tags.isEmpty()) return@forEach
                replaceIntervalTags__needTransaction(interval.id, features.tags)
                db.intervalQueries.updateNoteById(
                    id = interval.id,
                    note = features.copy(tags = emptyList()).textWithFeatures().takeIf { it.isNotBlank() },
                )
            }
        }

        private fun replaceTaskTags__needTransaction(taskId: Int, tags: List<String>) {
            db.taskTagQueries.deleteByTaskId(taskId)
            validateTags(tags).forEach { insertTag(taskId = taskId, intervalId = null, tag = it) }
        }

        internal fun replaceIntervalTags__needTransaction(intervalId: Int, tags: List<String>) {
            db.taskTagQueries.deleteByIntervalId(intervalId)
            validateTags(tags).forEach { insertTag(taskId = null, intervalId = intervalId, tag = it) }
        }

        private fun validateTags(tags: List<String>): List<String> {
            val normalized = tags.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
            if (normalized.any { !TAG_PATTERN.matches(it) })
                throw UiException("Use lowercase letters, digits, and underscores only")
            return normalized
        }

        @OptIn(ExperimentalUuidApi::class)
        private fun insertTag(taskId: Int?, intervalId: Int?, tag: String) {
            db.taskTagQueries.insert(
                id = Uuid.random().toString(),
                task_id = taskId,
                interval_id = intervalId,
                tag = tag,
            )
        }

        override fun backupable__getAll(): List<Backupable__Item> =
            db.taskTagQueries.selectAll().executeAsList().map { it.toDb() }

        override fun backupable__restore(json: JsonElement) {
            val j = json.jsonArray
            db.taskTagQueries.insert(
                id = j.getString(0),
                task_id = j.getIntOrNull(1),
                interval_id = j.getIntOrNull(2),
                tag = j.getString(3),
            )
        }
    }

    override fun backupable__getId(): String = id

    override fun backupable__backup(): JsonElement = listOf(
        id, task_id, interval_id, tag,
    ).toJsonArray()

    override fun backupable__update(json: JsonElement) {
        val j = json.jsonArray
        db.taskTagQueries.updateById(
            task_id = j.getIntOrNull(1),
            interval_id = j.getIntOrNull(2),
            tag = j.getString(3),
            id = j.getString(0),
        )
    }

    override fun backupable__delete() {
        db.taskTagQueries.deleteById(id)
    }
}

private val TAG_PATTERN = "[a-z0-9_]+".toRegex()

private fun TaskTagSq.toDb() = TaskTagDb(
    id = id,
    task_id = task_id,
    interval_id = interval_id,
    tag = tag,
)
