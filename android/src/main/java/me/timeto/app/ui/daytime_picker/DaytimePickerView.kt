package me.timeto.app.ui.daytime_picker

import android.widget.NumberPicker
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import me.timeto.app.ui.HStack
import me.timeto.app.ui.ZStack
import me.timeto.app.ui.dpToPx

@Composable
fun DaytimePickerView(
    hour: Int,
    minute: Int,
    minutePrecision: Int = 5,
    modifier: Modifier = Modifier,
    onHourChanged: (Int) -> Unit,
    onMinuteChanged: (Int) -> Unit,
) {

    HStack(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {

        ZStack(
            modifier = Modifier.width(100.dp),
            contentAlignment = Alignment.Center,
        ) {
            AndroidView(
                modifier = Modifier.fillMaxWidth(),
                factory = { context ->
                    val hourIndexes = 0..23
                    NumberPicker(context).apply {
                        setOnValueChangedListener { _, _, new ->
                            onHourChanged(new)
                        }
                        displayedValues = hourIndexes.map { "$it".padStart(2, '0') }.toTypedArray()
                        textSize = dpToPx(18f).toFloat()
                        wrapSelectorWheel = false
                        minValue = 0
                        maxValue = hourIndexes.last
                        value = hour // Set last
                    }
                },
            )
        }

        ZStack(
            modifier = Modifier.width(100.dp),
            contentAlignment = Alignment.Center,
        ) {
            AndroidView(
                modifier = Modifier.fillMaxWidth(),
                factory = { context ->
                    val minuteValues = (0 until 60 step minutePrecision).toList()
                    NumberPicker(context).apply {
                        setOnValueChangedListener { _, _, new ->
                            onMinuteChanged(minuteValues[new])
                        }
                        textSize = dpToPx(18f).toFloat()
                        wrapSelectorWheel = false
                        minValue = 0
                        maxValue = minuteValues.lastIndex
                        displayedValues = minuteValues.map { "$it".padStart(2, '0') }.toTypedArray()
                        value = minuteValues.indexOf(minuteValues.minBy { kotlin.math.abs(it - minute) })
                    }
                },
                update = { picker ->
                    val minuteValues = (0 until 60 step minutePrecision).toList()
                    picker.setOnValueChangedListener { _, _, new -> onMinuteChanged(minuteValues[new]) }
                    picker.displayedValues = null
                    picker.minValue = 0
                    picker.maxValue = minuteValues.lastIndex
                    picker.displayedValues = minuteValues.map { "$it".padStart(2, '0') }.toTypedArray()
                    picker.value = minuteValues.indexOf(minuteValues.minBy { kotlin.math.abs(it - minute) })
                },
            )
        }
    }
}
