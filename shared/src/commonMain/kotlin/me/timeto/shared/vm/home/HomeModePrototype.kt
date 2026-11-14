package me.timeto.shared.vm.home

import me.timeto.shared.db.NoteFolderDb
import me.timeto.shared.TaskScheduleUi

sealed class HomeModePrototype {

    data class TaskFolder(
        val taskScheduleUi: TaskScheduleUi,
    ) : HomeModePrototype()

    data class NoteFolder(
        val noteFolderDb: NoteFolderDb,
    ) : HomeModePrototype()
}
