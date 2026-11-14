package me.timeto.shared.db

import app.cash.sqldelight.coroutines.asFlow
import dbsq.ProjectSq
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.jsonArray
import me.timeto.shared.backups.Backupable__Holder
import me.timeto.shared.backups.Backupable__Item
import me.timeto.shared.getInt
import me.timeto.shared.getIntOrNull
import me.timeto.shared.getString
import me.timeto.shared.toJsonArray
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

data class ProjectDb(
    val id: String,
    val name: String,
    val status: Status,
    val due_date: Int?,
    val estimate: Int?,
    val sort: Int,
) : Backupable__Item {

    enum class Status(val value: String) {
        Active("active"),
        Completed("completed"),
        Archived("archived");

        companion object {
            fun fromValue(value: String): Status =
                entries.firstOrNull { it.value == value } ?: Active
        }
    }

    companion object : Backupable__Holder {
        fun selectAllSorted(): List<ProjectDb> =
            db.projectQueries.selectAllSorted().executeAsList().map { it.toDb() }

        fun selectAllSortedFlow(): Flow<List<ProjectDb>> =
            db.projectQueries.selectAllSorted().asListFlow { toDb() }

        suspend fun selectByIdOrNull(id: String): ProjectDb? = dbIo {
            db.projectQueries.selectById(id).executeAsOneOrNull()?.toDb()
        }

        @OptIn(ExperimentalUuidApi::class)
        suspend fun insert(
            name: String,
            status: Status = Status.Active,
            dueDate: Int? = null,
            estimate: Int? = null,
            sort: Int = 0,
        ): ProjectDb = dbIo {
            val project = ProjectDb(
                id = Uuid.random().toString(),
                name = name,
                status = status,
                due_date = dueDate,
                estimate = estimate,
                sort = sort,
            )
            db.projectQueries.insert(
                id = project.id,
                name = project.name,
                status = project.status.value,
                due_date = project.due_date,
                estimate = project.estimate,
                sort = project.sort,
            )
            project
        }

        override fun backupable__getAll(): List<Backupable__Item> =
            db.projectQueries.selectAllSorted().executeAsList().map { it.toDb() }

        override fun backupable__restore(json: JsonElement) {
            val j = json.jsonArray
            db.projectQueries.insert(
                id = j.getString(0),
                name = j.getString(1),
                status = ProjectDb.Status.fromValue(j.getString(2)).value,
                due_date = j.getIntOrNull(3),
                estimate = j.getIntOrNull(4),
                sort = j.getInt(5),
            )
        }
    }

    suspend fun update(
        name: String = this.name,
        status: Status = this.status,
        dueDate: Int? = due_date,
        estimate: Int? = this.estimate,
        sort: Int = this.sort,
    ): Unit = dbIo {
        db.projectQueries.updateById(
            name = name,
            status = status.value,
            due_date = dueDate,
            estimate = estimate,
            sort = sort,
            id = id,
        )
    }

    suspend fun delete(): Unit = dbIo {
        db.projectQueries.deleteById(id)
    }

    override fun backupable__getId(): String = id

    override fun backupable__backup(): JsonElement = listOf(
        id, name, status.value, due_date, estimate, sort,
    ).toJsonArray()

    override fun backupable__update(json: JsonElement) {
        val j = json.jsonArray
        db.projectQueries.updateById(
            name = j.getString(1),
            status = Status.fromValue(j.getString(2)).value,
            due_date = j.getIntOrNull(3),
            estimate = j.getIntOrNull(4),
            sort = j.getInt(5),
            id = j.getString(0),
        )
    }

    override fun backupable__delete() {
        db.projectQueries.deleteById(id)
    }
}

private fun ProjectSq.toDb() = ProjectDb(
    id = id,
    name = name,
    status = ProjectDb.Status.fromValue(status),
    due_date = due_date,
    estimate = estimate,
    sort = sort,
)
