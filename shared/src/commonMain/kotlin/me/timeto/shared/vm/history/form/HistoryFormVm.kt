package me.timeto.shared.vm.history.form

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import me.timeto.shared.Cache
import me.timeto.shared.db.IntervalDb
import me.timeto.shared.launchExIo
import me.timeto.shared.time
import me.timeto.shared.textFeatures
import me.timeto.shared.DialogsManager
import me.timeto.shared.TextFeatures
import me.timeto.shared.UiException
import me.timeto.shared.db.ActivityDb
import me.timeto.shared.vm.Vm

class HistoryFormVm(
    initIntervalDb: IntervalDb,
) : Vm<HistoryFormVm.State>() {

    private val initTime: Int =
        initIntervalDb.time

    data class State(
        val initIntervalDb: IntervalDb,
        val activityDb: ActivityDb,
        val time: Int,
        val timerRaw: Int,
        val activitiesUi: List<ActivityUi>,
    ) {

        val title = "Edit Entry"
        val doneText = "Save"

        val activityTitle = "Activity"
        val activityNote: String =
            activityDb.name.textFeatures().textNoFeatures

        val notePlaceholder = "Note"
        val noteInit: String =
            (initIntervalDb.note ?: "").textFeatures().textNoFeatures
    }

    override val state = MutableStateFlow(
        State(
            initIntervalDb = initIntervalDb,
            activityDb = initIntervalDb.selectActivityDbCached(),
            time = initTime,
            timerRaw = (initIntervalDb.note ?: "").textFeatures().timerType?.rawValue ?: 0,
            activitiesUi = Cache.activitiesDb.map { ActivityUi(it) },
        )
    )

    fun setActivity(newActivityDb: ActivityDb) {
        state.update { it.copy(activityDb = newActivityDb) }
    }

    fun setTime(newTime: Int) {
        state.update { it.copy(time = newTime) }
    }

    fun setTimerRaw(newTimerRaw: Int) {
        state.update { it.copy(timerRaw = newTimerRaw.coerceAtMost(86_400).coerceAtLeast(-86_400)) }
    }

    fun save(
        note: String,
        dialogsManager: DialogsManager,
        onSuccess: () -> Unit,
    ) {
        val state = state.value
        val time: Int =
            state.time
        val intervalDb: IntervalDb =
            state.initIntervalDb
        val noteTf: TextFeatures =
            (intervalDb.note ?: "").textFeatures().copy(
                textNoFeatures = note,
                timerType = TextFeatures.TimerType.build(state.timerRaw),
            )
        launchExIo {
            try {
                intervalDb.updateEx(
                    newTime = time,
                    newActivityDb = state.activityDb,
                    newNote = noteTf.textWithFeatures(),
                )
                onUi { onSuccess() }
            } catch (e: UiException) {
                dialogsManager.alert(e.uiMessage)
            }
        }
    }

    fun moveToTasks(
        intervalDb: IntervalDb,
        dialogsManager: DialogsManager,
        onSuccess: () -> Unit,
    ) {
        HistoryFormUtils.moveToTasksUi(
            intervalDb = intervalDb,
            dialogsManager = dialogsManager,
            onSuccess = {
                onUi { onSuccess() }
            },
        )
    }

    fun delete(
        intervalDb: IntervalDb,
        dialogsManager: DialogsManager,
        onSuccess: () -> Unit,
    ) {
        HistoryFormUtils.deleteIntervalUi(
            intervalDb = intervalDb,
            dialogsManager = dialogsManager,
            onSuccess = {
                onUi { onSuccess() }
            },
        )
    }

    ///

    data class ActivityUi(
        val activityDb: ActivityDb,
    ) {
        val title: String =
            activityDb.name.textFeatures().textNoFeatures
    }

    data class TimerItemUi(
        val time: Int,
    ) {
        val title: String =
            HistoryFormUtils.makeTimeNote(time, withToday = false)
    }

    companion object {
        fun makeTimerItemsUi(selectedTime: Int, minutePrecision: Int): List<TimerItemUi> {
            val stepSeconds = minutePrecision * 60
            val start = selectedTime - 24 * 60 * 60
            val now = time()
            val end = minOf(selectedTime + 24 * 60 * 60, now)
            val firstTick = start - (start % stepSeconds)
            val secondsSet = (firstTick..end step stepSeconds).toMutableSet()
            if (selectedTime <= now) secondsSet.add(selectedTime)
            return secondsSet.sorted().map(::TimerItemUi)
        }
    }
}
