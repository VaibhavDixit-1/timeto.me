package me.timeto.app.ui.activity

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.material.Icon
import androidx.compose.material.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.collectAsState
import me.timeto.app.MainActivity
import me.timeto.app.R
import me.timeto.app.ui.*
import me.timeto.app.ui.history.HistoryFs
import me.timeto.app.ui.navigation.LocalNavigationFs
import me.timeto.app.ui.summary.SummaryCalendarFs
import me.timeto.app.ui.summary.SummaryChartView
import me.timeto.app.ui.summary.SummaryFs
import me.timeto.app.ui.summary.SummaryGraphView
import me.timeto.shared.vm.summary.SummaryVm

private enum class StatsView(val icon: Int, val title: String) {
    History(R.drawable.sf_calendar_medium_regular, "History"),
    Timeline(R.drawable.ph_clock_thin, "Timeline"),
    Graph(R.drawable.sf_chart_pie_medium_thin, "Graph"),
    Donut(R.drawable.chart_pie_slice_duotone, "Donut"),
}

@Composable
fun ActivityScreen(onClose: () -> Unit) {
    BackHandler { onClose() }
    val (summaryVm, summaryState) = rememberVm { SummaryVm() }
    val mainActivity = LocalActivity.current as MainActivity
    val statusBarHeight = mainActivity.statusBarHeightFlow.collectAsState().value
    var view by remember { mutableStateOf(StatsView.History) }
    var lockedPeriod by remember { mutableStateOf<String?>(null) }
    val navigationFs = LocalNavigationFs.current

    Screen {
        ZStack(Modifier.fillMaxSize()) {
            when (view) {
                StatsView.History -> HistoryFs(jumpToDay = summaryState.pickerTimeStart.localDay)
                StatsView.Timeline -> SummaryFs(summaryVm, summaryState)
                StatsView.Graph -> SummaryGraphView(summaryState.activitiesUi, statusBarHeight)
                StatsView.Donut -> SummaryChartView(summaryState.activitiesUi, statusBarHeight, 108.dp)
            }

            VStack(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                    .background(c.black.copy(alpha = .82f)).navigationBarsPadding(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (view == StatsView.History) {
                    ZStack(
                        modifier = Modifier.fillMaxWidth().height(44.dp).clickable {
                            navigationFs.push {
                                SummaryCalendarFs(summaryState.pickerTimeStart, summaryState.pickerTimeFinish) { start, finish ->
                                    summaryVm.setPeriod(start, finish)
                                }
                            }
                        },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = summaryState.dateTitle,
                            color = c.secondaryText,
                            fontSize = 13.sp,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        )
                    }
                } else {
                    HStack(Modifier.fillMaxWidth().height(44.dp), verticalAlignment = Alignment.CenterVertically) {
                        summaryState.periodHints.forEach { hint ->
                            val isLocked = lockedPeriod == hint.title
                            val active = summaryState.pickerTimeStart.localDay == hint.pickerTimeStart.localDay &&
                                summaryState.pickerTimeFinish.localDay == hint.pickerTimeFinish.localDay
                            val currentLock = rememberUpdatedState(lockedPeriod)
                            val currentActive = rememberUpdatedState(active)
                            ZStack(
                                modifier = Modifier.weight(1f).fillMaxHeight().pointerInput(hint.title) {
                                    detectTapGestures(
                                        onPress = {
                                            if ((currentLock.value == null || currentLock.value == hint.title) && !currentActive.value) {
                                                summaryVm.setPeriod(hint.pickerTimeStart, hint.pickerTimeFinish)
                                            }
                                            tryAwaitRelease()
                                        },
                                        onTap = {},
                                        onDoubleTap = {
                                            lockedPeriod = if (currentLock.value == hint.title) null else hint.title
                                        },
                                    )
                                },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = hint.title + if (isLocked) " •" else "",
                                    color = if (active) c.text else c.secondaryText,
                                    fontSize = 14.sp,
                                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                                )
                            }
                        }
                        ZStack(
                            modifier = Modifier.weight(1f).fillMaxHeight().clickable {
                                if (lockedPeriod == null) navigationFs.push {
                                    SummaryCalendarFs(summaryState.pickerTimeStart, summaryState.pickerTimeFinish) { start, finish ->
                                        summaryVm.setPeriod(start, finish)
                                    }
                                }
                            },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                "…",
                                color = if (summaryState.isCustomPeriodSelected) c.text else c.secondaryText,
                                fontSize = 14.sp,
                            )
                        }
                    }
                }
                HStack(Modifier.fillMaxWidth().height(48.dp)) {
                    StatsView.values().forEach { item ->
                        ZStack(
                            modifier = Modifier.weight(1f).fillMaxHeight().clickable { view = item },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                painter = painterResource(item.icon), contentDescription = item.title,
                                tint = if (view == item) c.blue else c.secondaryText,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}
