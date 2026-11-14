package me.timeto.shared.backups

import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlinx.serialization.json.*
import me.timeto.shared.UnixTime
import me.timeto.shared.db.*
import me.timeto.shared.SystemInfo
import me.timeto.shared.getInt
import me.timeto.shared.getIntOrNull
import me.timeto.shared.toHms

object Backup {

    suspend fun create(
        type: String,
        intervalsLimit: Int = Int.MAX_VALUE,
    ): String {
        val systemInfo = SystemInfo.instance
        val map: Map<String, JsonElement> = mapOf(
            // Meta
            "version" to JsonPrimitive(1),
            "type" to JsonPrimitive(type),
            "time" to JsonPrimitive(UnixTime().time),
            "system" to JsonObject(
                mapOf(
                    "build" to JsonPrimitive(systemInfo.build),
                    "version" to JsonPrimitive(systemInfo.version),
                    "os" to JsonPrimitive(systemInfo.osFullVersion),
                    "device" to JsonPrimitive(systemInfo.device),
                    "flavor" to JsonPrimitive(systemInfo.flavor),
                )
            ),
            // Data
            "activities" to ActivityDb.selectAll().modelsToJsonArray(),
            "intervals" to IntervalDb.selectDesc(intervalsLimit).modelsToJsonArray(),
            "projects" to ProjectDb.selectAllSorted().modelsToJsonArray(),
            "tasks" to TaskDb.selectAsc().modelsToJsonArray(),
            "task_tags" to TaskTagDb.selectAll().modelsToJsonArray(),
            "checklists" to ChecklistDb.selectAsc().modelsToJsonArray(),
            "checklist_items" to ChecklistItemDb.selectSorted().modelsToJsonArray(),
            "shortcuts" to ShortcutDb.selectAsc().modelsToJsonArray(),
            "repeatings" to RepeatingDb.selectAsc().modelsToJsonArray(),
            "events" to EventDb.selectAscByTime().modelsToJsonArray(),
            "event_templates" to EventTemplateDb.selectAscSorted().modelsToJsonArray(),
            "note_folders" to NoteFolderDb.selectAllSorted().modelsToJsonArray(),
            "notes" to NoteDb.selectAllSorted().modelsToJsonArray(),
            "kv" to KvDb.selectAll().modelsToJsonArray(),
        )
        return JsonObject(map).toString()
    }

    @Throws(Exception::class)
    fun restore(jString: String) {
        db.transaction {

            //
            // TRICK Do not use coroutines inside, it crashes transaction.

            val json = Json.parseToJsonElement(jString)

            db.taskQueries.deleteAll()
            db.taskTagQueries.deleteAll()
            db.projectQueries.deleteAll()
            db.intervalQueries.deleteAll()
            db.activityQueries.deleteAll()
            db.eventQueries.deleteAll()
            db.eventTemplateQueries.deleteAll()
            db.repeatingQueries.deleteAll()
            db.checklistItemQueries.deleteAll()
            db.checklistQueries.deleteAll()
            db.shortcutQueries.deleteAll()
            db.noteFolderQueries.deleteAll()
            db.noteQueries.deleteAll()
            db.kVQueries.deleteAll()

            json.mapJsonArray("activities") { ActivityDb.backupable__restore(it) }
            json.jsonObject["projects"]?.jsonArray?.forEach { ProjectDb.backupable__restore(it) }
            val folderActivities = json.jsonObject["task_folders"]?.jsonArray.orEmpty()
                .mapNotNull<JsonElement, Pair<Int, Int>> { folder ->
                    val values = folder.jsonArray
                    values.getIntOrNull(2)?.let { values.getInt(0) to it }
                }
                .toMap()
            json.mapJsonArray("tasks") { task ->
                if (task.size > 2 && !task[1].jsonPrimitive.isString) {
                    val values = task.toMutableList()
                    val activityId = folderActivities[values[1].jsonPrimitive.int]
                    if (activityId != null) {
                        val oldText = values[2].jsonPrimitive.content
                        if (!oldText.contains("{{goal_"))
                            values[2] = JsonPrimitive("$oldText {{goal_$activityId}}")
                    }
                    TaskDb.backupable__restore(JsonArray(values))
                } else {
                    TaskDb.backupable__restore(task)
                }
            }
            json.mapJsonArray("intervals") { IntervalDb.backupable__restore(it) }
            json.jsonObject["task_tags"]?.jsonArray?.forEach { TaskTagDb.backupable__restore(it) }
            json.mapJsonArray("checklists") { ChecklistDb.backupable__restore(it) }
            json.mapJsonArray("checklist_items") { ChecklistItemDb.backupable__restore(it) }
            json.mapJsonArray("shortcuts") { ShortcutDb.backupable__restore(it) }
            json.mapJsonArray("repeatings") { RepeatingDb.backupable__restore(it) }
            json.mapJsonArray("events") { EventDb.backupable__restore(it) }
            json.mapJsonArray("event_templates") { EventTemplateDb.backupable__restore(it) }
            json.mapJsonArray("note_folders") { NoteFolderDb.backupable__restore(it) }
            json.mapJsonArray("notes") { NoteDb.backupable__restore(it) }
            json.mapJsonArray("kv") { KvDb.backupable__restore(it) }
            TaskTagDb.migrateLegacyTextTags__needTransaction()
        }
    }

    fun prepFileName(unixTime: UnixTime, prefix: String): String {
        val year = unixTime.year().toString()
        val month = unixTime.month().toString().padStart(2, '0')
        val day = unixTime.dayOfMonth().toString().padStart(2, '0')
        val (h, m, s) = (unixTime.utcTime() % 86_400).toHms()
            .map { it.toString().padStart(2, '0') }
        return "${prefix}${year}_${month}_${day}_${h}_${m}_${s}.json"
    }

    @Throws(Exception::class)
    fun fileNameToUnixTime(fileName: String): UnixTime {
        val regex = "(\\d{4})_(\\d{2})_(\\d{2})_(\\d{2})_(\\d{2})_(\\d{2})\\.json$".toRegex()
        val match = regex.find(fileName) ?: throw Exception("Backup.fileNameToUnixTime($fileName)")
        val v = match.groupValues.drop(1).map { it.toInt() }
        val dateTime = LocalDateTime(v[0], v[1], v[2], v[3], v[4], v[5], 0)
        val time = dateTime.toInstant(TimeZone.currentSystemDefault()).epochSeconds.toInt()
        return UnixTime(time)
    }
}

///

private inline fun JsonElement.mapJsonArray(
    key: String,
    block: (JsonArray) -> Unit,
) {
    this.jsonObject[key]!!.jsonArray.forEach { block(it.jsonArray) }
}

private fun List<Backupable__Item>.modelsToJsonArray() =
    JsonArray(this.map { it.backupable__backup() })
