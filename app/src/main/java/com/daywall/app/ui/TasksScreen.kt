package com.daywall.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.work.WorkInfo
import androidx.work.WorkManager
import com.daywall.app.R
import com.daywall.app.core.MAX_TITLE
import com.daywall.app.core.ONCE
import com.daywall.app.core.Task
import com.daywall.app.core.add
import com.daywall.app.core.delete
import com.daywall.app.core.edit
import com.daywall.app.core.toggle
import com.daywall.app.data.TaskStore
import com.daywall.app.wallpaper.WallpaperSync
import java.time.LocalDate

private val Green = Color(0xFF22C55E)

@Composable
fun TasksScreen(store: TaskStore) {
    val tasks by store.tasks.collectAsState()
    var input by rememberSaveable { mutableStateOf("") }
    var inputDays by rememberSaveable { mutableStateOf(ONCE) }
    val today by store.today.collectAsState()
    var editingId by rememberSaveable { mutableStateOf<Long?>(null) }
    val heading by store.title.collectAsState()
    var editingHeading by rememberSaveable { mutableStateOf(false) }

    val context = LocalContext.current
    val workFlow = remember {
        WorkManager.getInstance(context).getWorkInfosForUniqueWorkFlow(WallpaperSync.WORK_NAME)
    }
    val work by workFlow.collectAsState(initial = emptyList())
    val failed = work.any { it.state == WorkInfo.State.FAILED }

    fun submit() {
        if (input.isBlank()) return
        store.update { it.add(input, inputDays) }
        input = ""
        inputDays = ONCE
    }

    Column(
        Modifier.fillMaxSize().background(Color.Black).safeDrawingPadding().imePadding()
            .padding(horizontal = 20.dp),
    ) {
        Text(
            stringResource(R.string.app_name),
            color = Color.White,
            fontSize = 30.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(top = 20.dp),
        )
        Row(
            Modifier.fillMaxWidth().clickable { editingHeading = true }.padding(vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(heading, color = Color.Gray, fontSize = 18.sp, modifier = Modifier.weight(1f))
            Icon(painterResource(R.drawable.ic_edit), stringResource(R.string.edit_heading), tint = Color.Gray)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                placeholder = { Text(stringResource(R.string.new_task_hint)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { submit() }),
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = { submit() }) { Text(stringResource(R.string.add), fontSize = 18.sp) }
        }
        // Offered once the user starts typing, so the screen stays clean.
        if (input.isNotBlank()) RepeatPicker(inputDays) { inputDays = it }
        if (failed) {
            Text(
                stringResource(R.string.wallpaper_error),
                color = Color(0xFFFF6B6B),
                modifier = Modifier.clickable { WallpaperSync.request(context) }.padding(vertical = 12.dp),
            )
        }
        if (tasks.isEmpty()) {
            Text(stringResource(R.string.empty), color = Color.Gray, modifier = Modifier.padding(top = 32.dp))
        }
        LazyColumn(Modifier.fillMaxWidth().weight(1f).padding(top = 12.dp)) {
            items(tasks, key = { it.id }) { task ->
                TaskRow(
                    task = task,
                    today = today,
                    onToggle = {
                        store.refreshDay()
                        store.update { it.toggle(task.id, store.today.value) }
                    },
                    onEdit = { editingId = task.id },
                    onDelete = { store.update { it.delete(task.id) } },
                )
            }
        }
    }

    if (editingHeading) {
        EditDialog(
            dialogTitle = R.string.edit_heading,
            initial = heading,
            maxLength = MAX_TITLE,
            onSave = { it, _ ->
                store.setTitle(it)
                editingHeading = false
            },
            onDismiss = { editingHeading = false },
        )
    }

    tasks.firstOrNull { it.id == editingId }?.let { task ->
        EditDialog(
            dialogTitle = R.string.edit_task,
            initial = task.title,
            days = task.days,
            onSave = { title, days ->
                store.update { it.edit(task.id, title, days ?: ONCE) }
                editingId = null
            },
            onDismiss = { editingId = null },
        )
    }
}

@Composable
private fun TaskRow(task: Task, today: LocalDate, onToggle: () -> Unit, onEdit: () -> Unit, onDelete: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        val due = task.isDue(today)
        Checkbox(
            checked = task.isDone(today),
            enabled = due,
            onCheckedChange = { onToggle() },
            colors = CheckboxDefaults.colors(
                checkedColor = Color.Black,
                checkmarkColor = Green,
                uncheckedColor = Color.White,
            ),
        )
        Column(Modifier.weight(1f).padding(horizontal = 8.dp)) {
            // Dimmed: not scheduled today, so it is not on the wallpaper.
            Text(task.title, color = if (due) Color.White else Color.Gray, fontSize = 22.sp)
            if (task.days != ONCE) Text(repeatLabel(task.days), color = Color.Gray, fontSize = 13.sp)
        }
        IconButton(onClick = onEdit) {
            Icon(painterResource(R.drawable.ic_edit), stringResource(R.string.edit), tint = Color.Gray)
        }
        IconButton(onClick = onDelete) {
            Icon(painterResource(R.drawable.ic_delete), stringResource(R.string.delete), tint = Color.Gray)
        }
    }
}

@Composable
private fun EditDialog(
    dialogTitle: Int,
    initial: String,
    onSave: (String, Int?) -> Unit,
    onDismiss: () -> Unit,
    maxLength: Int = Int.MAX_VALUE,
    days: Int? = null,
) {
    var value by rememberSaveable(initial) { mutableStateOf(initial) }
    var selected by rememberSaveable(days) { mutableStateOf(days) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(dialogTitle)) },
        text = {
            Column {
                OutlinedTextField(value = value, onValueChange = { value = it.take(maxLength) }, singleLine = true)
                selected?.let { current -> RepeatPicker(current) { selected = it } }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(value, selected) }, enabled = value.isNotBlank()) {
                Text(stringResource(R.string.save))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}
