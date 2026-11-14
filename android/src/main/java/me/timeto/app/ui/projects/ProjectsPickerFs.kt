package me.timeto.app.ui.projects

import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import me.timeto.app.ui.Screen
import me.timeto.app.ui.footer.BottomRightActionRow
import me.timeto.app.ui.form.plain.FormPlainButtonSelection
import me.timeto.app.ui.form.plain.FormPlainPaddingTop
import me.timeto.app.ui.header.Header
import me.timeto.app.ui.header.HeaderActionButton
import me.timeto.app.ui.header.HeaderCancelButton
import me.timeto.app.ui.navigation.LocalNavigationLayer
import me.timeto.shared.db.ProjectDb

@Composable
fun ProjectsPickerFs(
    activeProjects: List<ProjectDb>,
    initialProject: ProjectDb?,
    onDone: (ProjectDb?) -> Unit,
) {
    val navigationLayer = LocalNavigationLayer.current
    val selectedProject = remember { mutableStateOf(initialProject) }

    Screen {
        val scrollState = rememberLazyListState()
        Header(
            title = "Project",
            scrollState = scrollState,
            actionButton = null,
            cancelButton = HeaderCancelButton(
                text = "Cancel",
                onClick = { navigationLayer.close() },
            ),
        )
        LazyColumn(
            modifier = Modifier.weight(1f),
            state = scrollState,
        ) {
            item { FormPlainPaddingTop() }
            item {
                FormPlainButtonSelection(
                    title = "None",
                    isSelected = selectedProject.value == null,
                    isFirst = true,
                    modifier = Modifier,
                    onClick = { selectedProject.value = null },
                )
            }
            activeProjects.forEach { project ->
                item(key = project.id) {
                    FormPlainButtonSelection(
                        title = project.name,
                        isSelected = selectedProject.value?.id == project.id,
                        isFirst = false,
                        modifier = Modifier,
                        onClick = { selectedProject.value = project },
                    )
                }
            }
        }
        BottomRightActionRow(
            text = "Done",
            onClick = {
                onDone(selectedProject.value)
                navigationLayer.close()
            },
        )
    }
}
