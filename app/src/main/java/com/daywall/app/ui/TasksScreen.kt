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
import com.daywall.app.core.Task
import com.daywall.app.core.add
import com.daywall.app.core.delete
import com.daywall.app.core.rename
import com.daywall.app.core.toggle
import com.daywall.app.data.TaskStore
import com.daywall.app.wallpaper.WallpaperSync

private val Green = Color(0xFF22C55E)

@Composable
fun TasksScreen(store: TaskStore) {
    val tasks by store.tasks.collectAsState()
    var input by rememberSaveable { mutableStateOf("") }
    var editingId by rememberSaveable { mutableStateOf<Long?>(null) }

    val context = LocalContext.current
    val workFlow = remember {
        WorkManager.getInstance(context).getWorkInfosForUniqueWorkFlow(WallpaperSync.WORK_NAME)
    }
    val work by workFlow.collectAsState(initial = emptyList())
    val failed = work.any { it.state == WorkInfo.State.FAILED }

    fun submit() {
        if (input.isBlank()) return
        store.update { it.add(input) }
        input = ""
    }

    Column(
        Modifier.fillMaxSize().background(Color.Black).safeDrawingPadding().imePadding()
            .padding(horizontal = 20.dp),
    ) {
        Text(
            "DAYWALL",
            color = Color.White,
            fontSize = 30.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(vertical = 20.dp),
        )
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
                    onToggle = { store.update { it.toggle(task.id) } },
                    onEdit = { editingId = task.id },
                    onDelete = { store.update { it.delete(task.id) } },
                )
            }
        }
    }

    tasks.firstOrNull { it.id == editingId }?.let { task ->
        EditDialog(
            task = task,
            onSave = { title ->
                store.update { it.rename(task.id, title) }
                editingId = null
            },
            onDismiss = { editingId = null },
        )
    }
}

@Composable
private fun TaskRow(task: Task, onToggle: () -> Unit, onEdit: () -> Unit, onDelete: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Checkbox(
            checked = task.done,
            onCheckedChange = { onToggle() },
            colors = CheckboxDefaults.colors(
                checkedColor = Color.Black,
                checkmarkColor = Green,
                uncheckedColor = Color.White,
            ),
        )
        Text(task.title, color = Color.White, fontSize = 22.sp, modifier = Modifier.weight(1f).padding(horizontal = 8.dp))
        IconButton(onClick = onEdit) {
            Icon(painterResource(R.drawable.ic_edit), stringResource(R.string.edit), tint = Color.Gray)
        }
        IconButton(onClick = onDelete) {
            Icon(painterResource(R.drawable.ic_delete), stringResource(R.string.delete), tint = Color.Gray)
        }
    }
}

@Composable
private fun EditDialog(task: Task, onSave: (String) -> Unit, onDismiss: () -> Unit) {
    var title by rememberSaveable(task.id) { mutableStateOf(task.title) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.edit_task)) },
        text = { OutlinedTextField(value = title, onValueChange = { title = it }, singleLine = true) },
        confirmButton = {
            TextButton(onClick = { onSave(title) }, enabled = title.isNotBlank()) {
                Text(stringResource(R.string.save))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}
