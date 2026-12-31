package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.RateReview
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.RewardTask
import com.example.ui.components.CoinPill
import com.example.ui.components.GoldPrimaryButton
import com.example.ui.components.RoyalBlueButton
import com.example.ui.theme.CobaltBright
import com.example.ui.theme.CobaltRoyal
import com.example.ui.theme.GoldLight
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.NavyDeep
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskExecutionSheet(
    task: RewardTask,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSubmitVideo: (watchedSeconds: Long) -> Unit,
    onSubmitQuiz: (answerIndex: Int) -> Unit,
    onSubmitFeedback: (feedbackText: String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = task.title,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = task.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                CoinPill(coins = task.rewardCoins)
            }

            when (task.category) {
                "video" -> VideoTaskBody(
                    task = task,
                    isBusy = isBusy,
                    onSubmit = onSubmitVideo
                )
                "quiz" -> QuizTaskBody(
                    task = task,
                    isBusy = isBusy,
                    onSubmit = onSubmitQuiz
                )
                else -> FeedbackTaskBody(
                    isBusy = isBusy,
                    onSubmit = onSubmitFeedback
                )
            }
        }
    }
}

@Composable
private fun VideoTaskBody(
    task: RewardTask,
    isBusy: Boolean,
    onSubmit: (Long) -> Unit
) {
    val required = task.requiredSeconds.coerceAtLeast(5L).toInt()
    var elapsed by remember(task.id) { mutableIntStateOf(0) }
    var isPlaying by remember(task.id) { mutableStateOf(true) }

    LaunchedEffect(task.id, isPlaying) {
        while (isPlaying && elapsed < required) {
            delay(1000L)
            elapsed += 1
        }
    }

    val isDone = elapsed >= required
    val progress = (elapsed.toFloat() / required.toFloat()).coerceIn(0f, 1f)
    val points = task.videoTipPoints.lines().map { it.trim() }.filter { it.isNotEmpty() }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = NavyDeep
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(listOf(NavyDeep, CobaltRoyal, CobaltBright))
                )
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = GoldPrimary.copy(alpha = 0.22f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Timer,
                            contentDescription = null,
                            tint = GoldLight,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (isDone) "Poora dekha!" else "${elapsed}s / ${required}s",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = GoldLight
                        )
                    }
                }
                Surface(
                    onClick = { isPlaying = !isPlaying },
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.16f),
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isDone) Icons.Rounded.CheckCircle
                            else if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (isPlaying) "Pause" else "Play",
                            tint = if (isDone) GoldLight else Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }

            Text(
                text = task.videoTipHeadline.ifBlank { "Learning Clip" },
                style = MaterialTheme.typography.titleLarge,
                color = GoldLight
            )

            if (points.isNotEmpty()) {
                points.forEach { point ->
                    Text(
                        text = "• $point",
                        style = MaterialTheme.typography.bodyLarge,
                        color = Color.White.copy(alpha = 0.92f)
                    )
                }
            } else {
                Text(
                    text = "Kripya timer poora hone tak yeh in-app guide clip dekhein. Poora hone par coins claim button unlock ho jayega.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color.White.copy(alpha = 0.9f)
                )
            }

            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(999.dp)),
                color = GoldPrimary,
                trackColor = Color.White.copy(alpha = 0.2f)
            )
            Text(
                text = if (isDone) "Verification ready! Ab coins claim karein."
                else "In-app preview clip chal raha hai... ${required - elapsed}s baki",
                style = MaterialTheme.typography.labelMedium,
                color = Color.White.copy(alpha = 0.85f)
            )
        }
    }

    GoldPrimaryButton(
        text = if (isDone) "Coins Claim Karein (+${task.rewardCoins})" else "Poora Dekhein (${required - elapsed}s baki)",
        onClick = { onSubmit(elapsed.toLong()) },
        enabled = isDone,
        isLoading = isBusy,
        icon = Icons.Rounded.CheckCircle,
        testTag = "submit_video_task_button"
    )
}

@Composable
private fun QuizTaskBody(
    task: RewardTask,
    isBusy: Boolean,
    onSubmit: (Int) -> Unit
) {
    var selectedOption by remember(task.id) { mutableIntStateOf(-1) }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = Icons.Rounded.Quiz,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = task.quizQuestion.ifBlank { "Sahi jawab chunein:" },
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        task.quizOptions.forEachIndexed { idx, option ->
            val selected = selectedOption == idx
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("quiz_option_$idx")
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { selectedOption = idx },
                shape = RoundedCornerShape(14.dp),
                color = if (selected) GoldPrimary.copy(alpha = 0.16f)
                else MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    width = if (selected) 2.dp else 1.dp,
                    color = if (selected) GoldPrimary else MaterialTheme.colorScheme.outlineVariant
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = selected,
                        onClick = { selectedOption = idx }
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = option,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }

    Text(
        text = "Jawab server par private answer key se check hoga.",
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )

    GoldPrimaryButton(
        text = "Jawab Submit Karein (+${task.rewardCoins})",
        onClick = { onSubmit(selectedOption) },
        enabled = selectedOption >= 0,
        isLoading = isBusy,
        icon = Icons.Rounded.CheckCircle,
        testTag = "submit_quiz_task_button"
    )
}

@Composable
private fun FeedbackTaskBody(
    isBusy: Boolean,
    onSubmit: (String) -> Unit
) {
    var feedbackText by remember { mutableStateOf("") }
    val trimmedLen = feedbackText.trim().length
    val isValid = trimmedLen in 10..500

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.RateReview,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = "App ke design, tasks ya features ke baare mein apna honest sujhav likhein (kam se kam 10 akshar).",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
    }

    OutlinedTextField(
        value = feedbackText,
        onValueChange = { if (it.length <= 500) feedbackText = it },
        modifier = Modifier
            .fillMaxWidth()
            .height(130.dp)
            .testTag("feedback_input"),
        placeholder = { Text("Yahan apna feedback likhein...") },
        supportingText = {
            Text(
                text = if (trimmedLen < 10) "${10 - trimmedLen} aur akshar zaroori hain" else "$trimmedLen / 500 akshar",
                color = if (trimmedLen < 10) MaterialTheme.colorScheme.onSurfaceVariant else CobaltRoyal
            )
        },
        shape = RoundedCornerShape(16.dp)
    )

    RoyalBlueButton(
        text = "Feedback Bhejein aur Coins Paayein",
        onClick = { onSubmit(feedbackText) },
        enabled = isValid,
        isLoading = isBusy,
        icon = Icons.Rounded.CheckCircle,
        testTag = "submit_feedback_task_button"
    )
}
