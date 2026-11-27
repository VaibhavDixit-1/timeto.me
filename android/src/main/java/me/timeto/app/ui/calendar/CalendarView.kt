package me.timeto.app.ui.calendar

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import me.timeto.app.ui.HStack
import me.timeto.app.ui.VStack
import me.timeto.app.ui.c
import me.timeto.app.ui.rememberVm
import me.timeto.app.ui.Divider
import me.timeto.app.ui.SpacerW1
import me.timeto.app.ui.roundedShape
import me.timeto.shared.vm.calendar.CalendarVm
import me.timeto.shared.UnixTime

@Composable
fun CalendarView(
    modifier: Modifier,
    monthOnly: Boolean = false,
    selectedDays: Set<Int>? = null,
    onDateSelected: ((UnixTime) -> Unit)? = null,
) {

    val (_, state) = rememberVm(key1 = onDateSelected != null) {
        CalendarVm(includeHistory = onDateSelected != null)
    }

    val selectedDay = remember {
        mutableStateOf<Int?>(UnixTime().localDay)
    }
    val mode = remember { mutableStateOf("Month") }
    val months = if (onDateSelected != null) state.months.reversed() else state.months

    VStack(
        modifier = modifier,
    ) {

        if (!monthOnly) HStack(Modifier.padding(horizontal = 16.dp, vertical = 10.dp).background(c.fg, roundedShape).padding(3.dp)) {
            listOf("Day", "3 days", "Week", "Month").forEach { option ->
                Text(
                    text = option,
                    modifier = Modifier.weight(1f).background(
                        if (mode.value == option) c.gray4 else c.transparent,
                        roundedShape,
                    ).clickable { mode.value = option }.padding(vertical = 9.dp),
                    color = if (mode.value == option) c.text else c.secondaryText,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center,
                )
            }
        }

        if (!monthOnly && mode.value != "Month") {
            val count = when (mode.value) { "Day" -> 1; "3 days" -> 3; else -> 7 }
            val today = UnixTime().localDay
            val start = selectedDay.value ?: today
            HStack(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("‹", Modifier.background(c.fg, roundedShape).clickable { selectedDay.value = start - count }.padding(horizontal = 16.dp, vertical = 9.dp), color = c.text)
                Text(
                    text = if (start == today) "Today" else UnixTime.byLocalDay(start).let { "${UnixTime.monthNames3[it.month() - 1]} ${it.dayOfMonth()}" },
                    modifier = Modifier.weight(1f).clickable { selectedDay.value = today }.padding(12.dp),
                    color = c.text, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center,
                )
                Text("›", Modifier.background(c.fg, roundedShape).clickable { selectedDay.value = start + count }.padding(horizontal = 16.dp, vertical = 9.dp), color = c.text)
            }
            LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(bottom = 16.dp)) {
                items(count) { offset ->
                    val day = start + offset
                    CalendarDayView(unixDay = day)
                }
            }
        } else {

        VStack {

            HStack {

                state.weekTitles.forEach { weekTitle ->
                    Text(
                        text = weekTitle.title,
                        modifier = Modifier
                            .weight(1f),
                        color = if (weekTitle.isBusiness) c.text else c.secondaryText,
                        fontSize = 10.sp,
                        textAlign = TextAlign.Center,
                    )
                }
            }

            Divider(Modifier.padding(top = 2.dp))
        }

        LazyColumn(
            modifier = Modifier.weight(1f).let { if (onDateSelected != null) it.navigationBarsPadding() else it },
            contentPadding = PaddingValues(top = 8.dp),
        ) {

            months.forEach { month ->

                item {

                    HStack {

                        repeat(month.emptyStartDaysCount) {
                            SpacerW1()
                        }

                        Text(
                            text = month.title,
                            modifier = Modifier
                                .weight(1f)
                                .padding(top = 16.dp, bottom = 8.dp),
                            color = c.white,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                        )

                        repeat(month.emptyEndDaysCount) {
                            SpacerW1()
                        }
                    }

                    month.weeks.forEach { week ->

                        HStack {

                            week.forEach { day ->

                                if (day == null)
                                    SpacerW1()
                                else {

                                    val isSelected = selectedDays?.contains(day.unixDay)
                                        ?: (day.unixDay == selectedDay.value)
                                    val bgAnimate = animateColorAsState(
                                        if (isSelected) c.blue
                                        else if (day.isToday) c.purple
                                        else c.transparent
                                    )

                                    VStack(
                                        modifier = Modifier
                                            .weight(1f)
                                            .background(bgAnimate.value, roundedShape)
                                            .clickable {
                                                if (onDateSelected != null)
                                                    onDateSelected(UnixTime.byLocalDay(day.unixDay))
                                                else
                                                    selectedDay.value = if (selectedDay.value == day.unixDay) null else day.unixDay
                                            }
                                            .padding(bottom = 4.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                    ) {

                                        Divider()

                                        Text(
                                            text = day.title,
                                            modifier = Modifier.padding(top = 6.dp),
                                            color = if (day.isBusiness) c.white else c.secondaryText,
                                        )

                                        if (onDateSelected == null) day.previews.forEach { preview ->
                                            Text(
                                                text = preview,
                                                modifier = Modifier
                                                    .padding(horizontal = 2.dp),
                                                color = c.secondaryText,
                                                fontSize = 10.sp,
                                                lineHeight = 12.sp,
                                                fontWeight = FontWeight.Light,
                                                maxLines = 1,
                                                softWrap = false,
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        val selectedDayLocal = if (onDateSelected == null) week
                            .filterNotNull()
                            .firstOrNull { it.unixDay == selectedDay.value } else null

                        val isDaySelected = selectedDayLocal != null
                        AnimatedVisibility(
                            visible = isDaySelected,
                            enter = expandVertically(expandFrom = Alignment.Top),
                            exit = shrinkVertically(),
                        ) {
                            if (isDaySelected) {
                                CalendarDayView(
                                    unixDay = selectedDayLocal.unixDay,
                                )
                            }
                        }
                    }
                }
            }
        }
        }
    }
}
