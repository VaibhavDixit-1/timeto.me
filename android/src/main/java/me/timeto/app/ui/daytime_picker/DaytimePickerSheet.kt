package me.timeto.app.ui.daytime_picker

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import me.timeto.app.ui.VStack
import me.timeto.app.ui.ZStack
import me.timeto.app.ui.c
import me.timeto.app.ui.Screen
import me.timeto.app.ui.SpacerW1
import me.timeto.app.ui.header.sheet.HeaderSheet
import me.timeto.app.ui.header.sheet.HeaderSheetButton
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
                doneButton = HeaderSheetButton(
                    text = doneText,
                    onClick = {
                        val newDaytimeUi = DaytimeUi(
                            hour = selectedHour.intValue,
                            minute = selectedMinute.intValue,
                        )
                        onDone(newDaytimeUi)
                        navigationLayer.close()
                    },
                ),
                cancelButton = HeaderSheetButton(
                    text = "Cancel",
                    onClick = {
                        navigationLayer.close()
                    },
                ),
            )

            SpacerW1()

            DaytimePickerView(
                hour = selectedHour.intValue,
                minute = selectedMinute.intValue,
                minutePrecision = minutePrecision.intValue,
                onHourChanged = { hour -> selectedHour.intValue = hour },
                onMinuteChanged = { minute -> selectedMinute.intValue = minute },
            )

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
                    modifier = Modifier
                        .padding(top = 12.dp)
                        .clickable {
                            onRemove()
                            navigationLayer.close()
                        }
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    color = c.red,
                )
            }

            ZStack(Modifier.navigationBarsPadding())

            SpacerW1()
        }
    }
}
