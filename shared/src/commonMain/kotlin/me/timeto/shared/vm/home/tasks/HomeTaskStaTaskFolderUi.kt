package me.timeto.shared.vm.home.tasks

import me.timeto.shared.TaskScheduleUi
import me.timeto.shared.TaskUi
import me.timeto.shared.launchExIo
import me.timeto.shared.vm.home.bar.HomeBarAnimate

// STA - Swipe to Action
data class HomeTaskStaTaskScheduleUi(
    val taskUi: TaskUi,
    val taskScheduleUi: TaskScheduleUi,
) {

    val isSelected: Boolean =
        taskUi.taskDb.scheduled_date == taskScheduleUi.scheduledDate

    fun onTap() {
        launchExIo {
            taskUi.taskDb.updateScheduledDate(taskScheduleUi.scheduledDate)
            HomeBarAnimate.flow.emit(
                HomeBarAnimate.TaskFolder(
                    taskFolderId = taskScheduleUi.id,
                )
            )
        }
    }
}
