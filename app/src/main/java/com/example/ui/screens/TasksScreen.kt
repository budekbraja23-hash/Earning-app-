package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AssignmentTurnedIn
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.RateReview
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.RewardTask
import com.example.data.UiState
import com.example.ui.components.CenteredLoader
import com.example.ui.components.CoinPill
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GoldPrimaryButton
import com.example.ui.components.RoyalBlueButton
import com.example.ui.theme.CobaltBright
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.StatusApproved
import com.example.ui.theme.StatusApprovedBg

@Composable
fun TasksScreen(
    tasksState: UiState<List<RewardTask>>,
    completedTaskIds: Set<String>,
    isAdmin: Boolean,
    isBusy: Boolean,
    onCompleteTask: (RewardTask, Long, Int?, String?, () -> Unit) -> Unit,
    onOpenAdmin: () -> Unit
) {
    var selectedCategory by remember { mutableStateOf("all") }
    var activeTaskModal by remember { mutableStateOf<RewardTask?>(null) }

    val filters = listOf(
        "all" to "Sab",
        "video" to "Video",
        "quiz" to "Quiz",
        "feedback" to "Feedback"
    )

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Column {
                    Text(
                        text = "Aaj Ke Tasks",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Har task din mein ek baar (IST) poore karein. Verification ke baad coins add honge.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(filters) { (key, label) ->
                        val isSelected = selectedCategory == key
                        FilterChip(
                            selected = isSelected,
                            onClick = { selectedCategory = key },
                            label = {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NavyDeep,
                                selectedLabelColor = GoldPrimary
                            ),
                            modifier = Modifier.testTag("task_filter_$key")
                        )
                    }
                }
            }

            when (tasksState) {
                is UiState.Loading -> item { CenteredLoader("Tasks load ho rahe hain...") }
                is UiState.Error -> item {
                    EmptyStateCard(
                        icon = Icons.Rounded.Schedule,
                        title = "Tasks load nahi hue",
                        subtitle = tasksState.message
                    )
                }
                is UiState.Success -> {
                    val allTasks = tasksState.data
                    val filtered = if (selectedCategory == "all") allTasks
                    else allTasks.filter { it.category == selectedCategory }

                    if (filtered.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Rounded.AssignmentTurnedIn,
                                title = if (allTasks.isEmpty()) "Abhi koi task uplabdh nahi" else "Is category mein task nahi",
                                subtitle = if (allTasks.isEmpty()) {
                                    if (isAdmin) "Admin Panel se starter tasks ya naya task jodein."
                                    else "Naye daily tasks jaldi hi add kiye jayenge. Tab tak Daily Bonus aur Refer try karein!"
                                } else {
                                    "Dusra filter chun kar baaki tasks dekhein."
                                },
                                actionButton = if (isAdmin && allTasks.isEmpty()) {
                                    {
                                        GoldPrimaryButton(
                                            text = "Admin Panel Kholein",
                                            onClick = onOpenAdmin,
                                            icon = Icons.Rounded.Shield,
                                            testTag = "tasks_open_admin_button"
                                        )
                                    }
                                } else null
                            )
                        }
                    } else {
                        items(filtered, key = { it.id }) { task ->
                            val isCompleted = task.id in completedTaskIds
                            TaskCard(
                                task = task,
                                isCompleted = isCompleted,
                                onStart = { activeTaskModal = task }
                            )
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }

    activeTaskModal?.let { task ->
        TaskExecutionSheet(
            task = task,
            isBusy = isBusy,
            onDismiss = { if (!isBusy) activeTaskModal = null },
            onSubmitVideo = { seconds ->
                onCompleteTask(task, seconds, null, null) {
                    activeTaskModal = null
                }
            },
            onSubmitQuiz = { answerIdx ->
                onCompleteTask(task, 0L, answerIdx, null) {
                    activeTaskModal = null
                }
            },
            onSubmitFeedback = { text ->
                onCompleteTask(task, 0L, null, text) {
                    activeTaskModal = null
                }
            }
        )
    }
}

@Composable
private fun TaskCard(
    task: RewardTask,
    isCompleted: Boolean,
    onStart: () -> Unit
) {
    val (icon, categoryLabel, accent, ctaText) = when (task.category) {
        "video" -> TaskMeta(Icons.Rounded.PlayCircle, "Video • ${task.requiredSeconds}s", CobaltBright, "Video Dekhein")
        "quiz" -> TaskMeta(Icons.Rounded.Quiz, "Daily Quiz", GoldPrimary, "Quiz Khelein")
        else -> TaskMeta(Icons.Rounded.RateReview, "Feedback", StatusApproved, "Feedback Dein")
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("task_card_${task.id}"),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (isCompleted) StatusApproved.copy(alpha = 0.45f)
            else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (isCompleted) StatusApprovedBg else accent.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isCompleted) Icons.Rounded.CheckCircle else icon,
                            contentDescription = categoryLabel,
                            tint = if (isCompleted) StatusApproved else accent,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = categoryLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (isCompleted) StatusApproved else accent
                        )
                        Text(
                            text = task.title,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                CoinPill(coins = task.rewardCoins)
            }

            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = task.description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(14.dp))

            if (isCompleted) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = StatusApprovedBg
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 13.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = StatusApproved,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Aaj Poora Ho Gaya • Kal Phir Milega",
                            style = MaterialTheme.typography.labelLarge,
                            color = StatusApproved
                        )
                    }
                }
            } else {
                if (task.category == "quiz") {
                    GoldPrimaryButton(
                        text = "$ctaText (+${task.rewardCoins})",
                        onClick = onStart,
                        icon = icon,
                        testTag = "start_task_${task.id}"
                    )
                } else {
                    RoyalBlueButton(
                        text = "$ctaText (+${task.rewardCoins})",
                        onClick = onStart,
                        icon = icon,
                        testTag = "start_task_${task.id}"
                    )
                }
            }
        }
    }
}

private data class TaskMeta(
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val label: String,
    val accent: Color,
    val ctaText: String
)
