package me.timeto.shared.vm.summary

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import me.timeto.shared.UnixTime
import me.timeto.shared.vm.Vm

class SummaryCalendarVm(
    selectedStartTime: UnixTime,
    selectedFinishTime: UnixTime,
) : Vm<SummaryCalendarVm.State>() {

    private var customSelectedStartDate: UnixTime? = null

    data class State(
        val selectedDays: Set<Int>,
    )

    override val state = MutableStateFlow(
        State(
            selectedDays = (selectedStartTime.localDay..selectedFinishTime.localDay).toSet(),
        )
    )

    fun selectDate(
        unixTime: UnixTime,
        onSelectionComplete: (UnixTime, UnixTime) -> Unit,
    ) {
        val customSelectedStartDate = customSelectedStartDate
        if (customSelectedStartDate != null) {
            if (customSelectedStartDate.time <= unixTime.time)
                onSelectionComplete(customSelectedStartDate, unixTime)
            else
                onSelectionComplete(unixTime, customSelectedStartDate)
            return
        }
        this.customSelectedStartDate = unixTime
        state.update { state ->
            state.copy(selectedDays = setOf(unixTime.localDay))
        }
    }

    ///

}
