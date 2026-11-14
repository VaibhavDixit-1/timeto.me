package me.timeto.shared.vm.home.tasks

import me.timeto.shared.TaskScheduleUi

fun List<TaskScheduleUi>.homeTasksFoldersSorted(): List<TaskScheduleUi> = sortedBy {
    when {
        it.isToday -> -3
        it.isTomorrow -> -2
        it.isSomeday -> Int.MAX_VALUE
        else -> it.sort
    }
}
