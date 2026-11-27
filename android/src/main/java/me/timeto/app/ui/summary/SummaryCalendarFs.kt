package me.timeto.app.ui.summary

import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.unit.Dp
import me.timeto.app.MainActivity
import me.timeto.app.ui.Screen
import me.timeto.app.ui.calendar.CalendarView
import me.timeto.app.ui.rememberVm
import me.timeto.shared.UnixTime
import me.timeto.shared.vm.summary.SummaryCalendarVm

@Composable
fun SummaryCalendarFs(
    selectedStartTime: UnixTime,
    selectedFinishTime: UnixTime,
    onSelected: (UnixTime, UnixTime) -> Unit,
) {
    val mainActivity = LocalActivity.current as MainActivity
    val statusBarHeight: Dp = mainActivity.statusBarHeightFlow.collectAsState().value
    val navigationLayer = me.timeto.app.ui.navigation.LocalNavigationLayer.current
    val (vm, state) = rememberVm(selectedStartTime.localDay, selectedFinishTime.localDay) {
        SummaryCalendarVm(selectedStartTime, selectedFinishTime)
    }

    Screen {
        CalendarView(
            modifier = Modifier.fillMaxSize().padding(top = statusBarHeight),
            monthOnly = true,
            selectedDays = state.selectedDays,
            onDateSelected = { time ->
                vm.selectDate(time) { start, finish ->
                    onSelected(start, finish)
                    navigationLayer.close()
                }
            },
        )
    }
}
