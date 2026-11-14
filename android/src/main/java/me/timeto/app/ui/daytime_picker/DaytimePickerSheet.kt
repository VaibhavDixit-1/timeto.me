package me.timeto.app.ui.daytime_picker

import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import me.timeto.app.ui.VStack
import me.timeto.app.ui.ZStack
import me.timeto.app.ui.c
import me.timeto.app.ui.Screen
import me.timeto.app.ui.roundedShape
import me.timeto.app.ui.header.sheet.HeaderSheet
import me.timeto.app.ui.header.sheet.HeaderSheetButton
import me.timeto.app.ui.footer.BottomRightActionRow
import me.timeto.app.ui.navigation.LocalNavigationLayer
import me.timeto.shared.DaytimeUi

@Composable
fun DaytimePickerSheet(
    title: String,
    doneText: String,
    daytimeUi: DaytimeUi,
    withRemove: Boolean,
    onDone: (DaytimeUi) -> Unit,
    onRemove: () -> Unit,
) {

    val navigationLayer = LocalNavigationLayer.current

    val selectedHour = remember { mutableIntStateOf(daytimeUi.hour) }
    val selectedMinute = remember { mutableIntStateOf(daytimeUi.minute) }
    val minutePrecision = remember { mutableIntStateOf(5) }

    VStack {

        ZStack(Modifier.weight(1f))

        Screen(
            modifier = Modifier
                .weight(1f),
            bgColor = c.fg,
        ) {

            HeaderSheet(
                title = title,
                cancelButton = HeaderSheetButton(
                    text = "Cancel",
                    onClick = {
                        navigationLayer.close()
                    },
                ),
            )

            ZStack(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentAlignment = Alignment.BottomEnd,
            ) {
                DaytimePickerView(
                    hour = selectedHour.intValue,
                    minute = selectedMinute.intValue,
                    minutePrecision = minutePrecision.intValue,
                    modifier = Modifier.width(200.dp),
                    onHourChanged = { hour -> selectedHour.intValue = hour },
                    onMinuteChanged = { minute -> selectedMinute.intValue = minute },
                )
            }

            MinutePrecisionRow(
                precision = minutePrecision.intValue,
                onPrecisionChange = { precision ->
                    minutePrecision.intValue = precision
                    selectedMinute.intValue = (0 until 60 step precision).minBy { kotlin.math.abs(it - selectedMinute.intValue) }
                },
                modifier = Modifier.align(Alignment.End).padding(end = 16.dp, top = 8.dp),
            )

            if (withRemove) {
                androidx.compose.material.Text(
                    text = "Remove",
                    modifier = Modifier.align(Alignment.Start).padding(start = 16.dp, top = 8.dp)
                        .clip(roundedShape)
                        .background(c.homeFg)
                        .padding(horizontal = 12.dp, vertical = 7.dp)
                        .clickable { onRemove(); navigationLayer.close() },
                    color = c.red,
                )
            }

            BottomRightActionRow(
                text = doneText,
                onClick = {
                    onDone(DaytimeUi(hour = selectedHour.intValue, minute = selectedMinute.intValue))
                    navigationLayer.close()
                },
            )
        }
    }
}
