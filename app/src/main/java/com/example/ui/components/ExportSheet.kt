package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.TimecodeFormatter
import com.example.data.model.ExportSettings
import com.example.media.ExportProgressState
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldReady
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.StudioTextPrimary
import com.example.ui.theme.StudioTextSecondary
import com.example.ui.theme.StudioVoid

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExportBottomSheet(
    initialSettings: ExportSettings,
    exportState: ExportProgressState,
    onStartExport: (ExportSettings) -> Unit,
    onCancelExport: () -> Unit,
    onShareExport: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var resolution by remember { mutableStateOf(initialSettings.resolutionLabel) }
    var fps by remember { mutableIntStateOf(initialSettings.fps) }
    var useHevc by remember { mutableStateOf(initialSettings.useHevc) }

    ModalBottomSheet(
        onDismissRequest = {
            if (exportState !is ExportProgressState.Running) onDismiss()
        },
        containerColor = StudioSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "تصدير الفيديو النهائي (MP4 أوفلاين)",
                style = MaterialTheme.typography.headlineSmall,
                color = StudioTextPrimary
            )

            when (exportState) {
                ExportProgressState.Idle -> {
                    Text("الدقة", style = MaterialTheme.typography.titleSmall, color = StudioTextSecondary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("720p", "1080p", "2K", "4K").forEach { res ->
                            FilterChip(
                                selected = resolution == res,
                                onClick = { resolution = res },
                                label = { Text(res) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ElectricCyan.copy(alpha = 0.2f),
                                    selectedLabelColor = ElectricCyan
                                )
                            )
                        }
                    }

                    Text("معدل الإطارات", style = MaterialTheme.typography.titleSmall, color = StudioTextSecondary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(30, 60).forEach { f ->
                            FilterChip(
                                selected = fps == f,
                                onClick = { fps = f },
                                label = { Text("$f FPS") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ElectricCyan.copy(alpha = 0.2f),
                                    selectedLabelColor = ElectricCyan
                                )
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("ترميز H.265 (HEVC)", style = MaterialTheme.typography.bodyMedium, color = StudioTextPrimary)
                            Text("حجم أصغر مع جودة عالية", style = MaterialTheme.typography.bodySmall, color = StudioTextSecondary)
                        }
                        Switch(checked = useHevc, onCheckedChange = { useHevc = it })
                    }

                    Button(
                        onClick = { onStartExport(ExportSettings(resolution, fps, useHevc)) },
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = StudioVoid),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("confirm_export_button")
                    ) {
                        Icon(Icons.Filled.Download, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("بدء التصدير وحفظ في المعرض")
                    }
                }

                is ExportProgressState.Running -> {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = StudioSurfaceElevated,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("جاري المعالجة عبر محرك Media3...", style = MaterialTheme.typography.bodyMedium, color = StudioTextPrimary)
                                Text("${exportState.percent}%", style = MaterialTheme.typography.labelLarge, color = ElectricCyan)
                            }
                            LinearProgressIndicator(
                                progress = { exportState.percent / 100f },
                                color = ElectricCyan,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = onCancelExport,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("إلغاء التصدير", color = ErrorRed)
                    }
                }

                is ExportProgressState.Completed -> {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = EmeraldReady.copy(alpha = 0.14f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = EmeraldReady)
                                Text("تم تصدير الفيديو بنجاح!", style = MaterialTheme.typography.titleMedium, color = EmeraldReady)
                            }
                            Text(
                                text = "الحجم: ${TimecodeFormatter.formatFileSize(exportState.fileSizeBytes)} • حُفظ في Movies/ASYA Video Editor",
                                style = MaterialTheme.typography.bodySmall,
                                color = StudioTextPrimary
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = { onShareExport(exportState.filePath) },
                            colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = StudioVoid),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("مشاركة")
                        }
                        OutlinedButton(
                            onClick = onDismiss,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("تم")
                        }
                    }
                }

                is ExportProgressState.Failed -> {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = ErrorRed.copy(alpha = 0.15f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.ErrorOutline, contentDescription = null, tint = ErrorRed)
                            Text(exportState.message, style = MaterialTheme.typography.bodySmall, color = ErrorRed)
                        }
                    }
                    Button(
                        onClick = { onStartExport(ExportSettings(resolution, fps, useHevc)) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("إعادة المحاولة")
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}
