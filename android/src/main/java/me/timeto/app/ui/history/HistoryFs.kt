package me.timeto.app.ui.history

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.SnapPosition
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import me.timeto.app.MainActivity
import me.timeto.app.ui.HStack
import me.timeto.app.ui.H_PADDING_HALF
import me.timeto.app.ui.ZStack
import me.timeto.app.ui.c
import me.timeto.app.ui.history.form.HistoryFormFs
import me.timeto.app.ui.navigation.LocalNavigationFs
import me.timeto.app.ui.pxToDp
import me.timeto.app.ui.rememberVm
import me.timeto.app.toColor
import me.timeto.shared.UnixTime
import me.timeto.shared.vm.history.HistoryVm
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.distinctUntilChanged

private const val secondsPerScreen = 12 * 60 * 60
private val timelineControlsHeight = 92.dp

@Composable
fun HistoryFs(jumpToDay: Int? = null) {
    val mainActivity = LocalActivity.current as MainActivity
    val statusBarHeight: Dp = mainActivity.statusBarHeightFlow.collectAsState().value
    val navigationBarHeight = pxToDp(mainActivity.windowInsetsFlow.collectAsState().value.bottom).dp
    val timelineBottomInset = timelineControlsHeight + navigationBarHeight
    val navigationFs = LocalNavigationFs.current
    val (vm, state) = rememberVm { HistoryVm() }
    val scrollState = rememberLazyListState()
    val oldestDay = state.daysUi.firstOrNull()?.unixDay
    val latestOldestDay = rememberUpdatedState(oldestDay)
    val loadingOlderFromDay = remember { mutableStateOf<Int?>(null) }
    val requestedJumpDay = remember(jumpToDay) { mutableStateOf<Int?>(null) }
    val completedJumpDay = remember(jumpToDay) { mutableStateOf<Int?>(null) }
    val timelineEntries = remember(state.daysUi) {
        state.daysUi
            .asSequence()
            .flatMap { it.intervalsUi.asSequence() }
            .distinctBy { it.intervalDb.id }
            .sortedByDescending { it.intervalDb.time }
            .toList()
    }

    LaunchedEffect(jumpToDay, state.daysUi, timelineEntries) {
        val day = jumpToDay ?: return@LaunchedEffect
        if (completedJumpDay.value == day) return@LaunchedEffect
        if (state.daysUi.isEmpty()) return@LaunchedEffect
        if (state.daysUi.none { it.unixDay == day }) {
            if (requestedJumpDay.value != day) {
                requestedJumpDay.value = day
                vm.loadFromDay(day)
            }
            return@LaunchedEffect
        }

        if (timelineEntries.isNotEmpty()) {
            val nextDayStart = UnixTime.byLocalDay(day + 1).time
            val index = timelineEntries.indexOfFirst { it.intervalDb.time < nextDayStart }.coerceAtLeast(0)
            scrollState.scrollToItem(index)
            completedJumpDay.value = day
        }
    }

    LaunchedEffect(scrollState) {
        snapshotFlow {
            val layoutInfo = scrollState.layoutInfo
            layoutInfo.visibleItemsInfo.maxOfOrNull { it.index } to layoutInfo.totalItemsCount
        }.distinctUntilChanged().collect { (lastVisibleIndex, totalItems) ->
            val day = latestOldestDay.value ?: return@collect
            if (lastVisibleIndex != null && lastVisibleIndex >= totalItems - 3 && loadingOlderFromDay.value != day) {
                loadingOlderFromDay.value = day
                vm.loadNext {}
            }
        }
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val timelineHeight = (maxHeight - statusBarHeight - timelineBottomInset).coerceAtLeast(1.dp)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            state = scrollState,
            reverseLayout = true,
            flingBehavior = rememberSnapFlingBehavior(
                lazyListState = scrollState,
                snapPosition = SnapPosition.Start,
            ),
            contentPadding = PaddingValues(
                top = statusBarHeight,
                bottom = timelineBottomInset,
            ),
        ) {
            itemsIndexed(
                items = timelineEntries,
                key = { _, item -> "interval_${item.intervalDb.id}" },
            ) { _, intervalUi ->
                val entryHeight = timelineHeight * (intervalUi.durationSeconds.coerceAtLeast(1).toFloat() / secondsPerScreen)
                val showMetadata = entryHeight >= 14.dp
                val showNote = entryHeight >= 10.dp

                HStack(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(entryHeight)
                        .clickable {
                            navigationFs.push {
                                HistoryFormFs(
                                    initIntervalDb = intervalUi.intervalDb,
                                    withNoteAutoFocus = false,
                                )
                            }
                        },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (showMetadata) {
                        Text(
                            text = intervalUi.timeString,
                            modifier = Modifier.width(60.dp).padding(horizontal = H_PADDING_HALF),
                            color = c.text,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Medium,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            softWrap = false,
                        )
                    } else {
                        ZStack(Modifier.width(60.dp))
                    }

                    ZStack(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                            .background(intervalUi.color.toColor().copy(alpha = .22f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (showNote) {
                            Text(
                                text = intervalUi.text,
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                                color = c.text,
                                fontSize = if (showMetadata) 10.sp else 9.sp,
                                fontWeight = FontWeight.Medium,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    if (showMetadata) {
                        Text(
                            text = intervalUi.periodString,
                            modifier = Modifier.width(64.dp).padding(horizontal = H_PADDING_HALF),
                            color = c.secondaryText,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Light,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            softWrap = false,
                        )
                    } else {
                        ZStack(Modifier.width(64.dp))
                    }
                }
            }
        }
    }
}
