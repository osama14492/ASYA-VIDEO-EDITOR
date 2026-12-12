package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.rememberAsyncImagePainter
import com.example.R
import com.example.core.TimecodeFormatter
import com.example.data.model.AspectRatioPreset
import com.example.data.model.ExportSettings
import com.example.data.repository.ProjectModel
import com.example.ui.components.AspectRatioChip
import com.example.ui.components.ConnectivityStatusPill
import com.example.ui.theme.AmberGold
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldReady
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.StudioBackground
import com.example.ui.theme.StudioOutline
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.StudioTextMuted
import com.example.ui.theme.StudioTextPrimary
import com.example.ui.theme.StudioTextSecondary
import com.example.ui.theme.StudioVoid
import com.example.ui.theme.VioletAi
import com.example.ui.theme.VividMagenta
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudioHomeScreen(
    projects: List<ProjectModel>,
    exportSettings: ExportSettings,
    isOnline: Boolean,
    isCreating: Boolean,
    onCreateProject: (String, AspectRatioPreset, Uri?) -> Unit,
    onOpenProject: (String) -> Unit,
    onDeleteProject: (String) -> Unit,
    onSaveDefaultSettings: (String, Int, Boolean) -> Unit,
    onGoToTemplates: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showNewProjectSheet by remember { mutableStateOf(false) }
    var showSettingsDialog by remember { mutableStateOf(false) }
    var pickedInitialUri by remember { mutableStateOf<Uri?>(null) }

    val quickImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onCreateProject("مونتاج سريع", AspectRatioPreset.PORTRAIT_9_16, uri)
        }
    }

    val sheetMediaLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        pickedInitialUri = uri
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(StudioBackground),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 860.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Top Brand Bar
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "ASYA STUDIO PRO",
                            style = MaterialTheme.typography.headlineMedium,
                            color = StudioTextPrimary
                        )
                        Text(
                            text = stringResource(R.string.studio_tagline),
                            style = MaterialTheme.typography.bodySmall,
                            color = ElectricCyan
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ConnectivityStatusPill(isOnline = isOnline)
                        IconButton(
                            onClick = { showSettingsDialog = true },
                            modifier = Modifier.testTag("studio_settings_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Settings,
                                contentDescription = "إعدادات التصدير",
                                tint = StudioTextSecondary
                            )
                        }
                    }
                }
            }

            // Hero Banner Card
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(196.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .border(1.dp, StudioOutline, RoundedCornerShape(22.dp))
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_studio_hero_1797075377677),
                        contentDescription = stringResource(R.string.cd_hero_banner),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        StudioVoid.copy(alpha = 0.25f),
                                        StudioVoid.copy(alpha = 0.92f)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "مونتاج متعدد المسارات • تصحيح ألوان • قوالب ذكية",
                            style = MaterialTheme.typography.titleMedium,
                            color = StudioTextPrimary
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = { showNewProjectSheet = true },
                                enabled = !isCreating,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ElectricCyan,
                                    contentColor = StudioVoid
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("new_project_button")
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.new_project), fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = {
                                    quickImportLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                                    )
                                },
                                enabled = !isCreating,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("quick_import_button")
                            ) {
                                Icon(Icons.Filled.PhotoLibrary, contentDescription = null, tint = VividMagenta, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("استيراد سريع", color = StudioTextPrimary)
                            }
                        }
                    }
                }
            }

            // Hybrid Capability Highlights Strip
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CapabilityMiniCard(
                        title = "تايم لاين V1-V2-T1-A1",
                        subtitle = "يعمل أوفلاين",
                        accent = ElectricCyan,
                        icon = Icons.Filled.MovieCreation,
                        modifier = Modifier.weight(1f)
                    )
                    CapabilityMiniCard(
                        title = "LUT & RGB Scope",
                        subtitle = "تصحيح ألوان",
                        accent = EmeraldReady,
                        icon = Icons.Filled.Palette,
                        modifier = Modifier.weight(1f)
                    )
                    CapabilityMiniCard(
                        title = "Gemini AI",
                        subtitle = if (isOnline) "متصل الآن" else "عند الاتصال",
                        accent = VioletAi,
                        icon = Icons.Filled.AutoAwesome,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Projects Section Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "مشاريعك المحفوظة (${projects.size})",
                        style = MaterialTheme.typography.titleLarge,
                        color = StudioTextPrimary
                    )
                    TextButton(onClick = onGoToTemplates) {
                        Text("تصفح القوالب", color = AmberGold)
                    }
                }
            }

            if (projects.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = StudioSurface,
                        border = androidx.compose.foundation.BorderStroke(1.dp, StudioOutline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.MovieCreation,
                                contentDescription = null,
                                tint = ElectricCyan,
                                modifier = Modifier.size(40.dp)
                            )
                            Text(
                                text = "ابدأ أول مشروع مونتاج لك",
                                style = MaterialTheme.typography.titleMedium,
                                color = StudioTextPrimary
                            )
                            Text(
                                text = "أنشئ مشروعاً جديداً، استورد فيديو من جهازك، أو اختر قالباً جاهزاً يعمل فوراً بدون إنترنت.",
                                style = MaterialTheme.typography.bodySmall,
                                color = StudioTextSecondary
                            )
                            Spacer(Modifier.height(4.dp))
                            OutlinedButton(onClick = onGoToTemplates) {
                                Text("فتح القوالب الجاهزة", color = ElectricCyan)
                            }
                        }
                    }
                }
            } else {
                items(projects, key = { it.id }) { project ->
                    ProjectItemCard(
                        project = project,
                        onOpen = { onOpenProject(project.id) },
                        onDelete = { onDeleteProject(project.id) }
                    )
                }
            }
        }
    }

    if (showNewProjectSheet) {
        var title by remember { mutableStateOf("مشروع جديد") }
        var ratio by remember { mutableStateOf(AspectRatioPreset.PORTRAIT_9_16) }

        ModalBottomSheet(
            onDismissRequest = { showNewProjectSheet = false },
            containerColor = StudioSurface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("إنشاء مشروع مونتاج جديد", style = MaterialTheme.typography.headlineSmall, color = StudioTextPrimary)
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("اسم المشروع") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("اختر مقاس العرض (Aspect Ratio)", style = MaterialTheme.typography.titleSmall, color = StudioTextSecondary)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AspectRatioPreset.entries.forEach { preset ->
                        AspectRatioChip(
                            preset = preset,
                            selected = ratio == preset,
                            onClick = { ratio = preset }
                        )
                    }
                }
                OutlinedButton(
                    onClick = {
                        sheetMediaLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.PhotoLibrary, contentDescription = null, tint = ElectricCyan)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (pickedInitialUri == null) "اختيار فيديو أو صورة أولية (اختياري)"
                        else "تم تحديد الوسائط ✓"
                    )
                }
                Button(
                    onClick = {
                        showNewProjectSheet = false
                        val uriToUse = pickedInitialUri
                        pickedInitialUri = null
                        onCreateProject(title, ratio, uriToUse)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = StudioVoid),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("create_project_confirm")
                ) {
                    Text("فتح الاستوديو", fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(12.dp))
            }
        }
    }

    if (showSettingsDialog) {
        var res by remember { mutableStateOf(exportSettings.resolutionLabel) }
        var fps by remember { mutableIntStateOf(exportSettings.fps) }
        var hevc by remember { mutableStateOf(exportSettings.useHevc) }

        AlertDialog(
            onDismissRequest = { showSettingsDialog = false },
            containerColor = StudioSurface,
            title = { Text("إعدادات التصدير الافتراضية") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("الدقة الافتراضية", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("720p", "1080p", "4K").forEach { item ->
                            FilterChip(selected = res == item, onClick = { res = item }, label = { Text(item) })
                        }
                    }
                    Text("معدل الإطارات", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(30, 60).forEach { f ->
                            FilterChip(selected = fps == f, onClick = { fps = f }, label = { Text("${f}fps") })
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("ترميز H.265 HEVC")
                        Switch(checked = hevc, onCheckedChange = { hevc = it })
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onSaveDefaultSettings(res, fps, hevc)
                        showSettingsDialog = false
                    }
                ) {
                    Text("حفظ", color = ElectricCyan)
                }
            },
            dismissButton = {
                TextButton(onClick = { showSettingsDialog = false }) {
                    Text("إلغاء")
                }
            }
        )
    }
}

@Composable
private fun CapabilityMiniCard(
    title: String,
    subtitle: String,
    accent: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = StudioSurface,
        border = androidx.compose.foundation.BorderStroke(1.dp, StudioOutline)
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
            Text(title, style = MaterialTheme.typography.labelSmall, color = StudioTextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = accent, maxLines = 1)
        }
    }
}

@Composable
private fun ProjectItemCard(
    project: ProjectModel,
    onOpen: () -> Unit,
    onDelete: () -> Unit
) {
    val dateLabel = remember(project.updatedAt) {
        SimpleDateFormat("dd MMM • HH:mm", Locale.getDefault()).format(Date(project.updatedAt))
    }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onOpen)
            .testTag("project_card_${project.id}"),
        shape = RoundedCornerShape(16.dp),
        color = StudioSurface,
        border = androidx.compose.foundation.BorderStroke(1.dp, StudioOutline)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(width = 78.dp, height = 60.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(StudioSurfaceElevated),
                contentAlignment = Alignment.Center
            ) {
                if (project.thumbnailPath != null && File(project.thumbnailPath).exists()) {
                    Image(
                        painter = rememberAsyncImagePainter(File(project.thumbnailPath)),
                        contentDescription = project.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(Icons.Filled.MovieCreation, contentDescription = null, tint = ElectricCyan)
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = project.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = StudioTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = TimecodeFormatter.formatShort(project.totalDurationMs),
                        style = MaterialTheme.typography.labelSmall,
                        color = ElectricCyan
                    )
                    Text("• ${project.aspectRatio.label}", style = MaterialTheme.typography.labelSmall, color = StudioTextSecondary)
                    Text("• ${project.timeline.mainClips.size} مقاطع", style = MaterialTheme.typography.bodySmall, color = StudioTextMuted)
                }
                Text(text = dateLabel, style = MaterialTheme.typography.bodySmall, color = StudioTextMuted)
            }

            IconButton(onClick = onDelete) {
                Icon(Icons.Filled.DeleteOutline, contentDescription = "حذف المشروع", tint = ErrorRed)
            }
        }
    }
}
