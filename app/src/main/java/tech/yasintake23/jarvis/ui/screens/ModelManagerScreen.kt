package tech.yasintake23.jarvis.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import tech.yasintake23.jarvis.core.domain.AgentRole
import tech.yasintake23.jarvis.core.domain.CompatibilityLevel
import tech.yasintake23.jarvis.core.domain.ModelMetadata
import tech.yasintake23.jarvis.core.model.ImportProgress
import tech.yasintake23.jarvis.core.model.ModelSessionManager
import tech.yasintake23.jarvis.core.model.SafModelImporter
import tech.yasintake23.jarvis.ui.theme.AmberWarning
import tech.yasintake23.jarvis.ui.theme.DangerRed
import tech.yasintake23.jarvis.ui.theme.DarkBackground
import tech.yasintake23.jarvis.ui.theme.DarkBorder
import tech.yasintake23.jarvis.ui.theme.DarkSurface
import tech.yasintake23.jarvis.ui.theme.DarkSurfaceVariant
import tech.yasintake23.jarvis.ui.theme.JarvisCyan
import tech.yasintake23.jarvis.ui.theme.NeonGreen
import tech.yasintake23.jarvis.ui.theme.TextMuted
import tech.yasintake23.jarvis.ui.theme.TextPrimary
import tech.yasintake23.jarvis.ui.theme.TextSecondary

@Composable
fun ModelManagerScreen(
    modelImporter: SafModelImporter,
    sessionManager: ModelSessionManager,
    onBack: () -> Unit
) {
    val coroutineScope = rememberCoroutineScope()
    val assignedModels by sessionManager.assignedModels.collectAsState()
    val activeModel by sessionManager.activeModel.collectAsState()
    val isTransitioning by sessionManager.isTransitioning.collectAsState()

    var importedModels by remember { mutableStateOf<List<ModelMetadata>>(emptyMap<String, ModelMetadata>().values.toList()) }
    var importStatus by remember { mutableStateOf<String?>(null) }
    var importProgressPct by remember { mutableStateOf(0) }

    fun refreshModels() {
        val files = modelImporter.listImportedModels()
        importedModels = files.map { file ->
            val existing = assignedModels.values.find { it.filePath == file.absolutePath }
            existing ?: modelImporter.inspectAndCreateMetadata(file)
        }
    }

    LaunchedEffect(Unit) {
        refreshModels()
    }

    // Storage Access Framework document picker
    val documentPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            coroutineScope.launch {
                importStatus = "Importing model from SAF..."
                modelImporter.importModel(uri).collect { progress ->
                    when (progress) {
                        is ImportProgress.Progress -> {
                            importProgressPct = progress.percentage
                            importStatus = "Importing: ${progress.bytesCopied / (1024 * 1024)} MB (${progress.percentage}%)"
                        }
                        is ImportProgress.Success -> {
                            importStatus = "Model imported successfully: ${progress.metadata.name}"
                            importProgressPct = 100
                            refreshModels()
                        }
                        is ImportProgress.Failure -> {
                            importStatus = "Error: ${progress.error}"
                        }
                    }
                }
            }
        }
    }

    val memoryMetrics = sessionManager.getMemoryMetrics()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBackground)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Title & Actions
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "MODEL MANAGER",
                        color = JarvisCyan,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                    Text(
                        text = "Local GGUF & LiteRT Runtime Repositories",
                        color = TextSecondary,
                        fontSize = 12.sp
                    )
                }

                Button(
                    onClick = {
                        documentPickerLauncher.launch(
                            arrayOf(
                                "application/octet-stream",
                                "*/*"
                            )
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = JarvisCyan),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Icon(Icons.Default.FileUpload, contentDescription = "Import", tint = Color.Black, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Import SAF", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }
        }

        // Memory & Sequential Status Telemetry
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, DarkBorder, RoundedCornerShape(12.dp)),
                colors = CardDefaults.cardColors(containerColor = DarkSurface),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "SEQUENTIAL RAM FOOTPRINT",
                        color = TextSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Active Loaded Model:", color = TextSecondary, fontSize = 12.sp)
                        Text(
                            text = if (isTransitioning) "TRANSITIONING..." else (activeModel?.name ?: "None (Zero Native RAM Used)"),
                            color = if (activeModel != null) NeonGreen else TextMuted,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Heap / Native Allocated:", color = TextSecondary, fontSize = 12.sp)
                        Text(
                            text = "${memoryMetrics.appHeapUsedMb} MB / ${memoryMetrics.appNativeAllocatedMb} MB",
                            color = TextPrimary,
                            fontSize = 12.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }
        }

        // Quick Start / Sample Model Initializer
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, DarkBorder, RoundedCornerShape(12.dp)),
                colors = CardDefaults.cardColors(containerColor = DarkSurfaceVariant),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = JarvisCyan, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "OFFLINE TEST STARTER",
                            color = TextPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Initialize lightweight sample model containers (Qwen 0.5B for Analyst, Gemma 2B for Planner, Vision for Operator) to test full offline execution.",
                        color = TextSecondary,
                        fontSize = 11.sp
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = {
                            coroutineScope.launch {
                                importStatus = "Generating sample models..."
                                val m1 = modelImporter.createLocalSampleModel("Qwen2.5-0.5B-Instruct", AgentRole.ANALYST)
                                val m2 = modelImporter.createLocalSampleModel("Gemma-2-2B-it", AgentRole.PLANNER)
                                val m3 = modelImporter.createLocalSampleModel("JARVIS-Vision-Screen", AgentRole.OPERATOR)
                                sessionManager.assignModelToRole(AgentRole.ANALYST, m1)
                                sessionManager.assignModelToRole(AgentRole.PLANNER, m2)
                                sessionManager.assignModelToRole(AgentRole.OPERATOR, m3)
                                refreshModels()
                                importStatus = "Sample models created and assigned to all 3 roles!"
                            }
                        },
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text("Initialize 3 Agent Models", color = JarvisCyan, fontSize = 12.sp)
                    }
                }
            }
        }

        // Import progress indicator
        if (importStatus != null) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = DarkSurface),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(text = importStatus!!, color = JarvisCyan, fontSize = 12.sp)
                        if (importProgressPct in 1..99) {
                            Spacer(modifier = Modifier.height(6.dp))
                            LinearProgressIndicator(
                                progress = { importProgressPct / 100f },
                                modifier = Modifier.fillMaxWidth(),
                                color = JarvisCyan,
                            )
                        }
                    }
                }
            }
        }

        // Imported Models List Header
        item {
            Text(
                text = "IMPORTED MODELS (${importedModels.size})",
                color = TextSecondary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace
            )
        }

        if (importedModels.isEmpty()) {
            item {
                Text(
                    text = "No models imported yet. Click 'Import SAF' or 'Initialize 3 Agent Models' above.",
                    color = TextMuted,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(vertical = 12.dp)
                )
            }
        } else {
            items(importedModels) { model ->
                ModelItemCard(
                    model = model,
                    isCurrentlyLoaded = activeModel?.id == model.id || activeModel?.filePath == model.filePath,
                    assignedRole = assignedModels.entries.find { it.value.filePath == model.filePath }?.key ?: model.assignedRole,
                    onAssignRole = { role ->
                        sessionManager.assignModelToRole(role, model)
                        refreshModels()
                    },
                    onDelete = {
                        modelImporter.deleteModel(model.filePath)
                        refreshModels()
                    }
                )
            }
        }
    }
}

@Composable
fun ModelItemCard(
    model: ModelMetadata,
    isCurrentlyLoaded: Boolean,
    assignedRole: AgentRole?,
    onAssignRole: (AgentRole) -> Unit,
    onDelete: () -> Unit
) {
    var showRoleMenu by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, if (isCurrentlyLoaded) JarvisCyan else DarkBorder, RoundedCornerShape(12.dp)),
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = model.name,
                        color = TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${model.fileName} • ${model.fileSize / (1024 * 1024)} MB • ${model.format.displayName}",
                        color = TextSecondary,
                        fontSize = 11.sp
                    )
                }

                // Load Status Badge
                Box(
                    modifier = Modifier
                        .background(
                            if (isCurrentlyLoaded) NeonGreen.copy(alpha = 0.2f) else DarkSurfaceVariant,
                            RoundedCornerShape(6.dp)
                        )
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = if (isCurrentlyLoaded) "ACTIVE IN RAM" else "UNLOADED",
                        color = if (isCurrentlyLoaded) NeonGreen else TextMuted,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Compatibility status
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = when (model.compatibility.level) {
                        CompatibilityLevel.COMPATIBLE -> Icons.Default.CheckCircle
                        CompatibilityLevel.DEGRADED_PERFORMANCE -> Icons.Default.Warning
                        else -> Icons.Default.Warning
                    },
                    contentDescription = null,
                    tint = when (model.compatibility.level) {
                        CompatibilityLevel.COMPATIBLE -> NeonGreen
                        CompatibilityLevel.DEGRADED_PERFORMANCE -> AmberWarning
                        else -> DangerRed
                    },
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = model.compatibility.reason,
                    color = TextSecondary,
                    fontSize = 11.sp
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Role Assignment & Actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box {
                    Button(
                        onClick = { showRoleMenu = true },
                        colors = ButtonDefaults.buttonColors(containerColor = DarkSurfaceVariant),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = "Assigned: ${assignedRole?.displayName ?: "Unassigned"}",
                            color = JarvisCyan,
                            fontSize = 12.sp
                        )
                    }

                    DropdownMenu(
                        expanded = showRoleMenu,
                        onDismissRequest = { showRoleMenu = false }
                    ) {
                        AgentRole.values().forEach { role ->
                            DropdownMenuItem(
                                text = { Text(role.displayName) },
                                onClick = {
                                    showRoleMenu = false
                                    onAssignRole(role)
                                }
                            )
                        }
                    }
                }

                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(Icons.Default.Delete, contentDescription = "Delete", tint = DangerRed)
                }
            }
        }
    }
}
