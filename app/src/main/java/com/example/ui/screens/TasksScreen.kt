package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PersonOutline
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.BusinessTask
import com.example.data.DEFAULT_TASK_CATEGORIES
import com.example.data.TaskPriority
import com.example.data.TaskStatus
import com.example.data.UiState
import com.example.ui.ScreenTopBar
import com.example.ui.components.AccentChip
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorBanner
import com.example.ui.components.PriorityBadge
import com.example.ui.components.StatusPill
import com.example.ui.theme.CyanPulse
import com.example.ui.theme.EmeraldSpark
import com.example.ui.theme.IndigoBeam
import com.example.viewmodel.ColcoreViewModel
import com.example.viewmodel.TaskAiState
import com.google.firebase.auth.FirebaseUser

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TasksScreen(
    viewModel: ColcoreViewModel,
    user: FirebaseUser,
    onOpenProfile: () -> Unit
) {
    val tasksState by viewModel.tasksState.collectAsStateWithLifecycle()
    val taskAiState by viewModel.taskAiState.collectAsStateWithLifecycle()

    var filterStatus by rememberSaveable { mutableStateOf<TaskStatus?>(null) }
    var editingTask by remember { mutableStateOf<BusinessTask?>(null) }
    var showTaskSheet by remember { mutableStateOf(false) }
    var showAiDialog by remember { mutableStateOf(false) }
    var taskToDelete by remember { mutableStateOf<BusinessTask?>(null) }

    val allTasks = (tasksState as? UiState.Success)?.data.orEmpty()
    val filteredTasks = remember(allTasks, filterStatus) {
        if (filterStatus == null) allTasks
        else allTasks.filter { TaskStatus.fromRaw(it.status) == filterStatus }
    }

    val doneCount = allTasks.count { TaskStatus.fromRaw(it.status) == TaskStatus.DONE }
    val urgentCount = allTasks.count {
        val p = TaskPriority.fromRaw(it.priority)
        (p == TaskPriority.HIGH || p == TaskPriority.CRITICAL) && TaskStatus.fromRaw(it.status) != TaskStatus.DONE
    }
    val progress = if (allTasks.isEmpty()) 0f else doneCount.toFloat() / allTasks.size.toFloat()

    Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Column(modifier = Modifier.fillMaxSize()) {
            ScreenTopBar(
                title = "Task Aziendali",
                subtitle = "Gestione operativa e pianificazione AI",
                user = user,
                onOpenProfile = onOpenProfile,
                trailingAction = {
                    IconButton(
                        onClick = {
                            viewModel.resetTaskAiState()
                            showAiDialog = true
                        },
                        modifier = Modifier.testTag("ai_generate_tasks_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = stringResource(R.string.cd_generate_tasks),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            )

            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 96.dp, top = 4.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                // KPI Executive Overview Card
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.large)
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        CyanPulse.copy(alpha = 0.14f),
                                        IndigoBeam.copy(alpha = 0.12f),
                                        MaterialTheme.colorScheme.surfaceContainer
                                    )
                                )
                            )
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large)
                            .padding(18.dp)
                    ) {
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "Avanzamento Team",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "$doneCount di ${allTasks.size} completati • $urgentCount prioritari",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = "${(progress * 100).toInt()}%",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = CyanPulse
                                )
                            }
                            Spacer(Modifier.height(12.dp))
                            LinearProgressIndicator(
                                progress = { progress },
                                color = CyanPulse,
                                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(50))
                            )
                            Spacer(Modifier.height(12.dp))
                            OutlinedButton(
                                onClick = {
                                    viewModel.resetTaskAiState()
                                    showAiDialog = true
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("Genera piano task con Colcore AI")
                            }
                        }
                    }
                }

                // Filter chips
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = filterStatus == null,
                            onClick = { filterStatus = null },
                            label = { Text("Tutti (${allTasks.size})") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.primary
                            )
                        )
                        TaskStatus.entries.forEach { st ->
                            val count = allTasks.count { TaskStatus.fromRaw(it.status) == st }
                            FilterChip(
                                selected = filterStatus == st,
                                onClick = { filterStatus = if (filterStatus == st) null else st },
                                label = { Text("${st.label} ($count)") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.primary
                                )
                            )
                        }
                    }
                }

                when (tasksState) {
                    is UiState.Loading -> {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 48.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }

                    is UiState.Error -> {
                        item {
                            ErrorBanner(
                                message = (tasksState as UiState.Error).message,
                                onDismiss = {}
                            )
                        }
                    }

                    is UiState.Success -> {
                        if (filteredTasks.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    icon = Icons.Rounded.TaskAlt,
                                    title = if (allTasks.isEmpty()) "Nessun task aziendale" else "Nessun task in questo stato",
                                    subtitle = if (allTasks.isEmpty()) {
                                        "Crea il tuo primo task manualmente o descrivi un obiettivo a Colcore per generare un piano completo."
                                    } else {
                                        "Cambia filtro per visualizzare gli altri task del tuo workspace."
                                    },
                                    actionLabel = if (allTasks.isEmpty()) "Genera con AI" else null,
                                    onAction = if (allTasks.isEmpty()) {
                                        {
                                            viewModel.resetTaskAiState()
                                            showAiDialog = true
                                        }
                                    } else null
                                )
                            }
                        } else {
                            items(items = filteredTasks, key = { it.id }) { task ->
                                TaskCard(
                                    task = task,
                                    onToggleDone = { viewModel.toggleTaskDone(task) },
                                    onEdit = {
                                        editingTask = task
                                        showTaskSheet = true
                                    },
                                    onDelete = { taskToDelete = task }
                                )
                            }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = {
                editingTask = null
                showTaskSheet = true
            },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp)
                .testTag("add_task_fab")
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = stringResource(R.string.cd_add_task)
            )
        }
    }

    if (showTaskSheet) {
        TaskEditorSheet(
            initialTask = editingTask,
            onDismiss = { showTaskSheet = false },
            onSave = { title, desc, status, priority, category, assignee, due ->
                val current = editingTask
                if (current == null) {
                    viewModel.createTask(title, desc, status, priority, category, assignee, due) {
                        showTaskSheet = false
                    }
                } else {
                    viewModel.updateTask(current.id, title, desc, status, priority, category, assignee, due) {
                        showTaskSheet = false
                    }
                }
            }
        )
    }

    if (showAiDialog) {
        AiTaskGeneratorDialog(
            state = taskAiState,
            onDismiss = {
                viewModel.resetTaskAiState()
                showAiDialog = false
            },
            onGenerate = { goal -> viewModel.generateTasksWithAi(goal) },
            onConfirmSave = { drafts ->
                viewModel.saveGeneratedTasks(drafts) { showAiDialog = false }
            }
        )
    }

    taskToDelete?.let { task ->
        AlertDialog(
            onDismissRequest = { taskToDelete = null },
            title = { Text("Eliminare il task?") },
            text = { Text("Vuoi eliminare \"${task.title}\"?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteTask(task.id)
                        taskToDelete = null
                    }
                ) {
                    Text(stringResource(R.string.action_delete), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { taskToDelete = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}

@Composable
private fun TaskCard(
    task: BusinessTask,
    onToggleDone: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val status = TaskStatus.fromRaw(task.status)
    val priority = TaskPriority.fromRaw(task.priority)
    val isDone = status == TaskStatus.DONE

    Surface(
        onClick = onEdit,
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.medium)
            .testTag("task_item_card")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                IconButton(
                    onClick = onToggleDone,
                    modifier = Modifier.testTag("toggle_task_button")
                ) {
                    Icon(
                        imageVector = if (isDone) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                        contentDescription = "Cambia stato task",
                        tint = if (isDone) EmeraldSpark else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f).padding(top = 6.dp)) {
                    Text(
                        text = task.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (isDone) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                        textDecoration = if (isDone) TextDecoration.LineThrough else TextDecoration.None
                    )
                    if (task.description.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = task.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2
                        )
                    }
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("delete_task_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = stringResource(R.string.cd_delete_item),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatusPill(status)
                PriorityBadge(priority)
                AccentChip(label = task.category, color = IndigoBeam)
            }
            if (!task.assignee.isNullOrBlank() || !task.dueDate.isNullOrBlank()) {
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.padding(start = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (!task.assignee.isNullOrBlank()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Rounded.PersonOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = task.assignee,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    if (!task.dueDate.isNullOrBlank()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Rounded.Schedule,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = task.dueDate,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TaskEditorSheet(
    initialTask: BusinessTask?,
    onDismiss: () -> Unit,
    onSave: (String, String, TaskStatus, TaskPriority, String, String?, String?) -> Unit
) {
    var title by remember { mutableStateOf(initialTask?.title.orEmpty()) }
    var description by remember { mutableStateOf(initialTask?.description.orEmpty()) }
    var status by remember { mutableStateOf(TaskStatus.fromRaw(initialTask?.status ?: TaskStatus.TODO.name)) }
    var priority by remember { mutableStateOf(TaskPriority.fromRaw(initialTask?.priority ?: TaskPriority.MEDIUM.name)) }
    var category by remember { mutableStateOf(initialTask?.category ?: DEFAULT_TASK_CATEGORIES.first()) }
    var assignee by remember { mutableStateOf(initialTask?.assignee.orEmpty()) }
    var dueDate by remember { mutableStateOf(initialTask?.dueDate.orEmpty()) }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (initialTask == null) "Nuovo Task Aziendale" else "Modifica Task",
                style = MaterialTheme.typography.headlineSmall
            )
            OutlinedTextField(
                value = title,
                onValueChange = { if (it.length <= 120) title = it },
                label = { Text("Titolo") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("task_title_input")
            )
            OutlinedTextField(
                value = description,
                onValueChange = { if (it.length <= 1000) description = it },
                label = { Text("Descrizione e deliverable") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth()
            )
            Text("Stato", style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TaskStatus.entries.forEach { st ->
                    FilterChip(
                        selected = status == st,
                        onClick = { status = st },
                        label = { Text(st.label) }
                    )
                }
            }
            Text("Priorità", style = MaterialTheme.typography.titleSmall)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TaskPriority.entries.forEach { p ->
                    FilterChip(
                        selected = priority == p,
                        onClick = { priority = p },
                        label = { Text(p.label) }
                    )
                }
            }
            Text("Area", style = MaterialTheme.typography.titleSmall)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DEFAULT_TASK_CATEGORIES.forEach { cat ->
                    FilterChip(
                        selected = category == cat,
                        onClick = { category = cat },
                        label = { Text(cat) }
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = assignee,
                    onValueChange = { if (it.length <= 80) assignee = it },
                    label = { Text("Responsabile") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = dueDate,
                    onValueChange = { if (it.length <= 40) dueDate = it },
                    label = { Text("Scadenza") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(4.dp))
            Button(
                onClick = {
                    onSave(
                        title,
                        description,
                        status,
                        priority,
                        category,
                        assignee.ifBlank { null },
                        dueDate.ifBlank { null }
                    )
                },
                enabled = title.isNotBlank(),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("save_task_button")
            ) {
                Text(stringResource(R.string.action_save), fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun AiTaskGeneratorDialog(
    state: TaskAiState,
    onDismiss: () -> Unit,
    onGenerate: (String) -> Unit,
    onConfirmSave: (List<com.example.data.AiTaskDraft>) -> Unit
) {
    var goal by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Text("Colcore Task AI")
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (state) {
                    is TaskAiState.Idle -> {
                        Text(
                            "Descrivi un obiettivo aziendale e Colcore genererà un piano di task prioritari pronti da salvare.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedTextField(
                            value = goal,
                            onValueChange = { goal = it },
                            label = { Text("Es. Lancio campagna B2B Q2") },
                            minLines = 3,
                            modifier = Modifier.fillMaxWidth().testTag("ai_task_goal_input")
                        )
                    }

                    is TaskAiState.Generating -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(vertical = 16.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
                            Spacer(Modifier.width(12.dp))
                            Text("Colcore sta scomponendo l'obiettivo...")
                        }
                    }

                    is TaskAiState.Error -> {
                        ErrorBanner(message = state.message, onDismiss = {})
                        OutlinedTextField(
                            value = goal,
                            onValueChange = { goal = it },
                            label = { Text("Obiettivo") },
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    is TaskAiState.Preview -> {
                        Text(
                            "Ecco ${state.drafts.size} task pronti da aggiungere:",
                            style = MaterialTheme.typography.titleSmall,
                            color = EmeraldSpark
                        )
                        state.drafts.forEach { d ->
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(d.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                    if (d.description.isNotBlank()) {
                                        Text(
                                            d.description,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        PriorityBadge(d.priority)
                                        AccentChip(d.category, IndigoBeam)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            when (state) {
                is TaskAiState.Preview -> Button(onClick = { onConfirmSave(state.drafts) }) {
                    Text("Salva tutti")
                }

                is TaskAiState.Generating -> {}
                else -> Button(
                    onClick = { onGenerate(goal) },
                    enabled = goal.isNotBlank(),
                    modifier = Modifier.testTag("confirm_ai_tasks_button")
                ) {
                    Text(stringResource(R.string.action_generate))
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}
