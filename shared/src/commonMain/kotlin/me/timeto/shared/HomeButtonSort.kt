package me.timeto.shared

import me.timeto.shared.db.ActivityDb
import me.timeto.shared.db.dbIo
import me.timeto.shared.vm.home.buttons.homeButtonsCellsCount

data class HomeButtonSort(
    val rowIdx: Int,
    val cellIdx: Int,
    val size: Int,
    val height: Int = 1,
) {

    val string = "$rowIdx:$cellIdx:$size:$height"

    companion object {

        const val visibleRows = 8
        const val maxHeight = 3

        fun parseOrNull(string: String): HomeButtonSort? {
            val raw: List<Int> =
                string.split(':').mapNotNull { it.toIntOrNull() }
            if (raw.size < 3)
                return null
            return HomeButtonSort(
                rowIdx = raw[0],
                cellIdx = raw[1],
                size = raw[2],
                height = raw.getOrNull(3) ?: 1,
            )
        }

        suspend fun findNextPosition(isHidden: Boolean, barSize: Int): HomeButtonSort = dbIo {
            findNextPositionSync(isHidden = isHidden, barSize = barSize)
        }

        fun findNextPositionSync(isHidden: Boolean, barSize: Int): HomeButtonSort {
            val filledCells: Set<String> = ActivityDb.selectAllSync().mapNotNull { activityDb ->
                val sort = parseOrNull(activityDb.home_button_sort) ?: return@mapNotNull null
                val cells = mutableListOf<String>()
                for (r in sort.rowIdx until (sort.rowIdx + sort.height)) {
                    for (c in sort.cellIdx until (sort.cellIdx + sort.size)) {
                        cells.add("$r:$c")
                    }
                }
                cells
            }.flatten().toSet()
            var rowIdx: Int =
                if (isHidden) visibleRows else 0
            while (true) {
                (0..(homeButtonsCellsCount - barSize)).forEach { cellStartIdx ->
                    val neededCells: Set<String> =
                        (0 until barSize).map { "$rowIdx:${cellStartIdx + it}" }.toSet()
                    if (filledCells.intersect(neededCells).isEmpty())
                        return HomeButtonSort(rowIdx, cellStartIdx, barSize, height = 1)
                }
                rowIdx++
            }
        }
    }
}
