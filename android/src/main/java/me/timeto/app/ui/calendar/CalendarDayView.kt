package me.timeto.app.ui.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import me.timeto.app.ui.HStack
import me.timeto.app.ui.H_PADDING_HALF
import me.timeto.app.ui.VStack
import me.timeto.app.ui.c
import me.timeto.app.ui.onePx
import me.timeto.app.ui.rememberVm
import me.timeto.app.ui.roundedShape
import me.timeto.app.ui.Divider
import me.timeto.app.ui.SpacerW1
import me.timeto.app.ui.calendar.list.CalendarListItemView
import me.timeto.app.ui.events.EventFormFs
import me.timeto.app.ui.history.form.HistoryFormFs
import me.timeto.app.ui.navigation.LocalNavigationFs
import me.timeto.app.ui.repeatings.list.RepeatingsListItemView
import me.timeto.shared.vm.calendar.CalendarDayVm
import me.timeto.shared.UnixTime.StringComponent
import me.timeto.shared.textFeatures

@Composable
fun CalendarDayView(
    unixDay: Int,
) {

    val navigationFs = LocalNavigationFs.current

    val (_, state) = rememberVm(unixDay) {
        CalendarDayVm(
            unixDay = unixDay,
        )
    }

    VStack(
        modifier = Modifier
            // Ignore swipe to action overflow
            .clipToBounds()
            .background(c.fg, me.timeto.app.ui.squircleShape),
    ) {

        Divider(color = c.blue)

        HStack(
            modifier = Modifier
                .padding(horizontal = H_PADDING_HALF)
                .padding(top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {

            Text(
                text = state.inNote,
                color = c.white,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
            )

            SpacerW1()

            Text(
                text = state.newEventText,
                modifier = Modifier
                    .clip(roundedShape)
                    .background(c.blue)
                    .clickable {
                        navigationFs.push {
                            EventFormFs(
                                initEventDb = null,
                                initText = null,
                                initTime = state.initTime,
                                onDone = {},
                            )
                        }
                    }
                    .padding(horizontal = 10.dp)
                    .padding(top = 2.dp + onePx, bottom = 2.dp),
                color = c.white,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
            )
        }

        state.tasks.forEach { task ->
            HStack(
                modifier = Modifier.fillMaxWidth().padding(horizontal = H_PADDING_HALF, vertical = 4.dp)
                    .background(c.gray5, roundedShape).padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("○", color = c.blue, fontSize = 17.sp, fontWeight = FontWeight.Medium)
                Text(task.text, modifier = Modifier.padding(start = 10.dp), color = c.text, fontSize = 14.sp, maxLines = 2)
            }
        }

        state.intervals.forEach { interval ->
            HStack(
                modifier = Modifier.fillMaxWidth().padding(horizontal = H_PADDING_HALF, vertical = 3.dp)
                    .background(c.gray5, roundedShape)
                    .clickable {
                        navigationFs.push {
                            HistoryFormFs(initIntervalDb = interval, withNoteAutoFocus = false)
                        }
                    }.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(interval.unixTime().getStringByComponents(StringComponent.hhmm24), color = c.blue, fontSize = 12.sp)
                Text(
                    text = "${interval.selectActivityDbCached().name.textFeatures().textNoFeatures} · ${(interval.note ?: "").textFeatures().textNoFeatures.ifBlank { "No note" }}",
                    modifier = Modifier.padding(start = 10.dp),
                    color = c.text,
                    fontSize = 13.sp,
                    maxLines = 1,
                )
            }
        }

        state.itemsUi.forEachIndexed { idx, itemUi ->
            val isFirst: Boolean = idx == 0
            when (itemUi) {
                is CalendarDayVm.ItemUi.EventUi -> {
                    key("event_${itemUi.calendarListEventUi.eventDb.id}") {
                        CalendarListItemView(
                            eventUi = itemUi.calendarListEventUi,
                            withTopDivider = !isFirst,
                            clip = RectangleShape,
                            modifier = Modifier,
                        )
                    }
                }

                is CalendarDayVm.ItemUi.RepeatingUi -> {
                    key("repeating_${itemUi.repeatingsListRepeatingUi.repeatingDb.id}") {
                        RepeatingsListItemView(
                            repeatingUi = itemUi.repeatingsListRepeatingUi,
                            withTopDivider = !isFirst,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(end = H_PADDING_HALF),
                        )
                    }
                }
            }
        }
    }
}
