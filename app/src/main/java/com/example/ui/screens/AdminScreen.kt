package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AppConstants
import com.example.data.RewardTask
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.WithdrawalRequest
import com.example.ui.AdminViewModel
import com.example.ui.components.CenteredLoader
import com.example.ui.components.CoinPill
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GoldPrimaryButton
import com.example.ui.components.RoyalBlueButton
import com.example.ui.components.WithdrawalStatusChip
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.StatusApproved
import com.example.ui.theme.StatusRejected

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminScreen(
    viewModel: AdminViewModel,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val tasksState by viewModel.tasksState.collectAsStateWithLifecycle()
    val usersState by viewModel.usersState.collectAsStateWithLifecycle()
    val withdrawalsState by viewModel.withdrawalsState.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val feedback by viewModel.feedback.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Requests, 1 = Tasks, 2 = Users
    var showAddTaskDialog by remember { mutableStateOf(false) }
    var reviewTarget by remember { mutableStateOf<Pair<WithdrawalRequest, Boolean>?>(null) }

    LaunchedEffect(feedback) {
        feedback?.let {
            snackbarHostState.showSnackbar(it.message)
            viewModel.clearFeedback()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Admin Panel",
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White
                        )
                        Text(
                            text = AppConstants.ADMIN_EMAIL,
                            style = MaterialTheme.typography.labelSmall,
                            color = GoldPrimary
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("admin_back_button")) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Wapas jayein",
                            tint = Color.White
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = NavyDeep)
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            SecondaryTabRow(
                selectedTabIndex = selectedTab,
                modifier = Modifier.widthIn(max = 720.dp)
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("Requests") },
                    modifier = Modifier.testTag("admin_tab_requests")
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Tasks") },
                    modifier = Modifier.testTag("admin_tab_tasks")
                )
                Tab(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    text = { Text("Users") },
                    modifier = Modifier.testTag("admin_tab_users")
                )
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (selectedTab) {
                    0 -> {
                        when (val state = withdrawalsState) {
                            is UiState.Loading -> item { CenteredLoader() }
                            is UiState.Error -> item {
                                EmptyStateCard(Icons.Rounded.Payments, "Error", state.message)
                            }
                            is UiState.Success -> {
                                if (state.data.isEmpty()) {
                                    item {
                                        EmptyStateCard(
                                            icon = Icons.Rounded.Payments,
                                            title = "Koi withdrawal request nahi",
                                            subtitle = "Jab users 100+ coins withdraw karenge, wo yahan dikhenge."
                                        )
                                    }
                                } else {
                                    items(state.data, key = { it.id }) { req ->
                                        AdminWithdrawalCard(
                                            request = req,
                                            isBusy = isBusy,
                                            onApprove = { reviewTarget = req to true },
                                            onReject = { reviewTarget = req to false }
                                        )
                                    }
                                }
                            }
                        }
                    }
                    1 -> {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                GoldPrimaryButton(
                                    text = "Naya Task Jodein",
                                    onClick = { showAddTaskDialog = true },
                                    icon = Icons.Rounded.Add,
                                    testTag = "admin_add_task_button",
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        when (val state = tasksState) {
                            is UiState.Loading -> item { CenteredLoader() }
                            is UiState.Error -> item {
                                EmptyStateCard(Icons.Rounded.TaskAlt, "Error", state.message)
                            }
                            is UiState.Success -> {
                                if (state.data.isEmpty()) {
                                    item {
                                        EmptyStateCard(
                                            icon = Icons.Rounded.AutoAwesome,
                                            title = "Abhi koi task nahi hai",
                                            subtitle = "Ek tap mein 4 Hinglish starter tasks (2 Video, 1 Quiz, 1 Feedback) add karein.",
                                            actionButton = {
                                                RoyalBlueButton(
                                                    text = "Starter Tasks Jodein (4)",
                                                    onClick = { viewModel.seedStarterTasks() },
                                                    isLoading = isBusy,
                                                    icon = Icons.Rounded.AutoAwesome,
                                                    testTag = "admin_seed_tasks_button"
                                                )
                                            }
                                        )
                                    }
                                } else {
                                    items(state.data, key = { it.id }) { task ->
                                        AdminTaskCard(
                                            task = task,
                                            onToggleActive = { viewModel.toggleTaskActive(task) },
                                            onDelete = { viewModel.deleteTask(task) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                    2 -> {
                        when (val state = usersState) {
                            is UiState.Loading -> item { CenteredLoader() }
                            is UiState.Error -> item {
                                EmptyStateCard(Icons.Rounded.Group, "Error", state.message)
                            }
                            is UiState.Success -> {
                                item {
                                    Text(
                                        text = "Total Registered Users: ${state.data.size}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onBackground
                                    )
                                }
                                items(state.data, key = { it.id }) { user ->
                                    AdminUserCard(user = user)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddTaskDialog) {
        AddTaskDialog(
            isBusy = isBusy,
            onDismiss = { if (!isBusy) showAddTaskDialog = false },
            onSave = { title, desc, category, reward, reqSec, headline, points, question, options, correctIdx ->
                viewModel.addTask(
                    title = title,
                    description = desc,
                    category = category,
                    rewardCoins = reward,
                    requiredSeconds = reqSec,
                    videoTipHeadline = headline,
                    videoTipPoints = points,
                    quizQuestion = question,
                    quizOptions = options,
                    correctOptionIndex = correctIdx,
                    onSuccess = { showAddTaskDialog = false }
                )
            }
        )
    }

    reviewTarget?.let { (request, approve) ->
        ReviewWithdrawalDialog(
            request = request,
            approve = approve,
            isBusy = isBusy,
            onDismiss = { if (!isBusy) reviewTarget = null },
            onConfirm = { note ->
                if (approve) viewModel.approveWithdrawal(request, note)
                else viewModel.rejectWithdrawal(request, note)
                reviewTarget = null
            }
        )
    }
}

@Composable
private fun AdminWithdrawalCard(
    request: WithdrawalRequest,
    isBusy: Boolean,
    onApprove: () -> Unit,
    onReject: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${request.userName} • ${request.coins} coins (${AppConstants.formatRupees(request.coins)})",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = "${request.userEmail}\nUPI: ${request.upiId}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                WithdrawalStatusChip(status = request.status)
            }
            if (request.adminNote.isNotBlank()) {
                Text(
                    text = "Note: ${request.adminNote}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            if (request.status == "pending") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onApprove,
                        enabled = !isBusy,
                        colors = ButtonDefaults.buttonColors(containerColor = StatusApproved, contentColor = Color.White),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("admin_approve_${request.id}")
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Approve")
                    }
                    OutlinedButton(
                        onClick = onReject,
                        enabled = !isBusy,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusRejected),
                        border = BorderStroke(1.dp, StatusRejected),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("admin_reject_${request.id}")
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Reject")
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminTaskCard(
    task: RewardTask,
    onToggleActive: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = task.category.uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = task.title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }
                CoinPill(coins = task.rewardCoins)
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = task.description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = if (task.active) "Active" else "Paused",
                        style = MaterialTheme.typography.labelMedium
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Switch(checked = task.active, onCheckedChange = { onToggleActive() })
                }
                IconButton(onClick = onDelete, modifier = Modifier.testTag("admin_delete_task_${task.id}")) {
                    Icon(
                        imageVector = Icons.Rounded.Delete,
                        contentDescription = "Task hatayein",
                        tint = StatusRejected
                    )
                }
            }
        }
    }
}

@Composable
private fun AdminUserCard(user: UserProfile) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = user.displayName,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
                Text(
                    text = user.email,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Code: ${user.referralCode} • Referrals: ${user.referralCount} • Withdrawn: ${user.totalWithdrawnCoins}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            CoinPill(coins = user.coinsBalance, prefix = "")
        }
    }
}

@Composable
private fun AddTaskDialog(
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, String, String, Long, Long, String, String, String, List<String>, Int) -> Unit
) {
    var category by remember { mutableStateOf("video") }
    var title by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var reward by remember { mutableStateOf("15") }
    var reqSec by remember { mutableStateOf("15") }
    var headline by remember { mutableStateOf("") }
    var points by remember { mutableStateOf("") }
    var quizQ by remember { mutableStateOf("") }
    var opt0 by remember { mutableStateOf("") }
    var opt1 by remember { mutableStateOf("") }
    var opt2 by remember { mutableStateOf("") }
    var opt3 by remember { mutableStateOf("") }
    var correctIdx by remember { mutableIntStateOf(0) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Naya Task Jodein") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("video", "quiz", "feedback").forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.replaceFirstChar { it.uppercase() }) }
                        )
                    }
                }
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Task Title") }, singleLine = true)
                OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") })
                OutlinedTextField(
                    value = reward,
                    onValueChange = { reward = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Reward Coins (1-200)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )
                if (category == "video") {
                    OutlinedTextField(
                        value = reqSec,
                        onValueChange = { reqSec = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Watch Seconds (5-180)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                    OutlinedTextField(value = headline, onValueChange = { headline = it }, label = { Text("Clip Headline") }, singleLine = true)
                    OutlinedTextField(value = points, onValueChange = { points = it }, label = { Text("Key Points (har line ek point)") })
                }
                if (category == "quiz") {
                    OutlinedTextField(value = quizQ, onValueChange = { quizQ = it }, label = { Text("Quiz Question") })
                    OutlinedTextField(value = opt0, onValueChange = { opt0 = it }, label = { Text("Option 1") }, singleLine = true)
                    OutlinedTextField(value = opt1, onValueChange = { opt1 = it }, label = { Text("Option 2") }, singleLine = true)
                    OutlinedTextField(value = opt2, onValueChange = { opt2 = it }, label = { Text("Option 3 (optional)") }, singleLine = true)
                    OutlinedTextField(value = opt3, onValueChange = { opt3 = it }, label = { Text("Option 4 (optional)") }, singleLine = true)
                    Text("Sahi Option Number:", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(0, 1, 2, 3).forEach { i ->
                            FilterChip(
                                selected = correctIdx == i,
                                onClick = { correctIdx = i },
                                label = { Text("#${i + 1}") }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = !isBusy,
                onClick = {
                    val opts = listOf(opt0, opt1, opt2, opt3).map { it.trim() }.filter { it.isNotEmpty() }
                    onSave(
                        title, desc, category,
                        reward.toLongOrNull() ?: 10L,
                        reqSec.toLongOrNull() ?: 15L,
                        headline, points, quizQ, opts, correctIdx
                    )
                }
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun ReviewWithdrawalDialog(
    request: WithdrawalRequest,
    approve: Boolean,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var note by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (approve) "Request Approve Karein?" else "Request Reject & Refund?")
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "${request.userName} • ${request.coins} coins (${AppConstants.formatRupees(request.coins)})\nUPI: ${request.upiId}",
                    style = MaterialTheme.typography.bodyMedium
                )
                if (!approve) {
                    Text(
                        text = "Reject karne par ${request.coins} coins user ke wallet mein automatically refund honge.",
                        style = MaterialTheme.typography.labelMedium,
                        color = StatusRejected
                    )
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { if (it.length <= 240) note = it },
                    label = { Text("Admin Note / UTR (optional)") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(enabled = !isBusy, onClick = { onConfirm(note) }) {
                Text(if (approve) "Approve" else "Reject & Refund")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
