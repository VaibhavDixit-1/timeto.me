package me.timeto.app.ui.history

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import me.timeto.app.ui.HStack
import me.timeto.app.ui.H_PADDING
import me.timeto.app.ui.H_PADDING_HALF
import me.timeto.app.MainActivity
import me.timeto.app.ui.ZStack
import me.timeto.app.ui.c
import me.timeto.app.ui.rememberVm
import me.timeto.app.ui.roundedShape
import me.timeto.app.ui.squircleShape
import me.timeto.app.toColor
import me.timeto.app.ui.history.form.HistoryFormFs
import me.timeto.app.ui.navigation.LocalNavigationFs
import me.timeto.shared.vm.history.HistoryVm

@Composable
fun HistoryFs(jumpToDay: Int? = null) {

    val mainActivity = LocalActivity.current as MainActivity
    val statusBarHeight: Dp =
        mainActivity.statusBarHeightFlow.collectAsState().value
    val navigationFs = LocalNavigationFs.current

    val (vm, state) = rememberVm {
        HistoryVm()
    }

    val scrollState = rememberLazyListState()

    LaunchedEffect(jumpToDay) {
        if (jumpToDay != null && state.daysUi.none { it.unixDay == jumpToDay }) vm.loadFromDay(jumpToDay)
    }

    LaunchedEffect(jumpToDay, state.daysUi) {
        if (jumpToDay != null && state.daysUi.any { it.unixDay == jumpToDay }) {
            val newerDays = state.daysUi.reversed().takeWhile { it.unixDay > jumpToDay }
            val targetIndex = newerDays.sumOf { it.intervalsUi.size + 1 }
            scrollState.animateScrollToItem(targetIndex)
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize(),
        state = scrollState,
        reverseLayout = true,
        contentPadding = PaddingValues(
            top = statusBarHeight,
            bottom = 108.dp,
        ),
    ) {

        state.daysUi.reversed().forEach { dayUi ->

            dayUi.intervalsUi.reversed().forEach { intervalUi ->

                item(key = "interval_${dayUi.unixDay}_${intervalUi.intervalDb.id}") {

                    HStack(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = H_PADDING_HALF)
                            .clip(squircleShape)
                            .clickable {
                                navigationFs.push {
                                    HistoryFormFs(
                                        initIntervalDb = intervalUi.intervalDb,
                                        withNoteAutoFocus = false,
                                    )
                                }
                            },
                    ) {

                        Text(
                            text = intervalUi.timeString,
                            modifier = Modifier
                                .width(60.dp)
                                .padding(vertical = 6.dp)
                                .padding(horizontal = H_PADDING_HALF),
                            color = if (intervalUi.isStartsPrevDay) c.transparent else c.text,
                            fontWeight = FontWeight.Medium,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            softWrap = false,
                        )

                        ZStack(
                            modifier = Modifier
                                .padding(vertical = 3.dp)
                                .weight(1f)
                                .clip(squircleShape)
                                .background(intervalUi.color.toColor().copy(alpha = .22f)),
                        ) {
                            Text(
                                text = intervalUi.text,
                                modifier = Modifier.fillMaxWidth().padding(horizontal = H_PADDING, vertical = 4.dp),
                                color = c.text,
                                fontWeight = FontWeight.Medium,
                                maxLines = 2,
                            )
                        }

                        Text(
                            text = intervalUi.periodString,
                            modifier = Modifier
                                .width(64.dp)
                                .padding(horizontal = H_PADDING_HALF)
                                .padding(vertical = 6.dp),
                            color = c.secondaryText,
                            fontWeight = FontWeight.Light,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }

            //
            // Header

            item(key = "day_${dayUi.unixDay}") {

                HStack(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 16.dp),
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Text(text = dayUi.dayText, color = c.secondaryText, fontSize = 14.sp)

                    LaunchedEffect(Unit) {
                        if (state.daysUi.first() == dayUi) {
                            vm.loadNext {}
                        }
                    }
                }
            }
        }
    }
}
