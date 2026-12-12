package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.repository.ProjectModel
import com.example.ui.components.ConnectivityStatusPill
import com.example.ui.theme.AmberGold
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.StudioBackground
import com.example.ui.theme.StudioOutline
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.StudioTextPrimary
import com.example.ui.theme.StudioTextSecondary
import com.example.ui.theme.StudioVoid
import com.example.ui.theme.VioletAi
import com.example.ui.viewmodel.DirectorUiState

@Composable
fun AiStudioScreen(
    isOnline: Boolean,
    projects: List<ProjectModel>,
    uiState: DirectorUiState,
    onAskDirector: (String, ProjectModel?) -> Unit,
    modifier: Modifier = Modifier
) {
    var promptText by remember { mutableStateOf("") }
    var selectedProject by remember { mutableStateOf<ProjectModel?>(projects.firstOrNull()) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(StudioBackground),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 860.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "المخرج الذكي AI",
                        style = MaterialTheme.typography.headlineMedium,
                        color = StudioTextPrimary
                    )
                    Text(
                        text = "يعمل عند الاتصال بالإنترنت عبر Firebase AI Logic",
                        style = MaterialTheme.typography.bodySmall,
                        color = VioletAi
                    )
                }
                ConnectivityStatusPill(isOnline = isOnline)
            }

            if (!isOnline) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = StudioSurface,
                    border = androidx.compose.foundation.BorderStroke(1.dp, AmberGold.copy(alpha = 0.5f))
                ) {
                    Text(
                        text = stringResource(R.string.offline_ai_notice),
                        style = MaterialTheme.typography.bodyMedium,
                        color = AmberGold,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }

            if (projects.isNotEmpty()) {
                Text("ربط بمشروع حالي:", style = MaterialTheme.typography.titleSmall, color = StudioTextSecondary)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    projects.forEach { proj ->
                        FilterChip(
                            selected = selectedProject?.id == proj.id,
                            onClick = { selectedProject = proj },
                            label = { Text(proj.title) }
                        )
                    }
                }
            }

            Text("اقتراحات سريعة:", style = MaterialTheme.typography.titleSmall, color = StudioTextSecondary)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    "اقترح خطة قص سريعة لريلز 30 ثانية",
                    "ما هي أفضل إعدادات ألوان لمشهد ليلي؟",
                    "اكتب هوك افتتاحي قوي لأول 3 ثوانٍ"
                ).forEach { chip ->
                    FilterChip(
                        selected = false,
                        onClick = {
                            promptText = chip
                            onAskDirector(chip, selectedProject)
                        },
                        label = { Text(chip, style = MaterialTheme.typography.bodySmall) }
                    )
                }
            }

            OutlinedTextField(
                value = promptText,
                onValueChange = { promptText = it },
                label = { Text("اسأل المخرج الذكي عن القص أو الألوان أو السكربت...") },
                minLines = 3,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ai_director_input")
            )

            Button(
                onClick = {
                    if (promptText.isNotBlank()) {
                        onAskDirector(promptText, selectedProject)
                    }
                },
                enabled = isOnline && promptText.isNotBlank() && uiState !is DirectorUiState.Loading,
                colors = ButtonDefaults.buttonColors(containerColor = VioletAi),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("ai_director_send")
            ) {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("تحليل وتوجيه")
            }

            when (uiState) {
                DirectorUiState.Idle -> {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = StudioSurface,
                        border = androidx.compose.foundation.BorderStroke(1.dp, StudioOutline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = ElectricCyan)
                                Text("جاهز لتوجيه مشروعك", style = MaterialTheme.typography.titleMedium, color = StudioTextPrimary)
                            }
                            Text(
                                text = "يمكنك طلب تحليل إيقاع المقاطع، اقتراح تدرجات ألوان سينمائية، أو كتابة نصوص افتتاحية قصيرة.",
                                style = MaterialTheme.typography.bodySmall,
                                color = StudioTextSecondary
                            )
                        }
                    }
                }

                DirectorUiState.Loading -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(color = VioletAi, modifier = Modifier.size(24.dp))
                        Spacer(Modifier.width(10.dp))
                        Text("المخرج الذكي يفكر...", color = StudioTextSecondary)
                    }
                }

                is DirectorUiState.Streaming -> {
                    ResponseCard(text = uiState.text, isStreaming = true)
                }

                is DirectorUiState.Success -> {
                    ResponseCard(text = uiState.text, isStreaming = false)
                }

                is DirectorUiState.Error -> {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = ErrorRed.copy(alpha = 0.14f),
                        border = androidx.compose.foundation.BorderStroke(1.dp, ErrorRed)
                    ) {
                        Text(
                            text = uiState.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = ErrorRed,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ResponseCard(text: String, isStreaming: Boolean) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = StudioSurfaceElevated,
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            if (isStreaming) VioletAi else ElectricCyan.copy(alpha = 0.5f)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = if (isStreaming) "يكتب الآن..." else "توصية المخرج الذكي",
                style = MaterialTheme.typography.labelLarge,
                color = ElectricCyan
            )
            Text(
                text = text,
                style = MaterialTheme.typography.bodyLarge,
                color = StudioTextPrimary
            )
        }
    }
}
