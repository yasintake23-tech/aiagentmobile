package tech.yasintake23.jarvis.ui.screens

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
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import tech.yasintake23.jarvis.core.memory.MemoryRepository
import tech.yasintake23.jarvis.core.memory.SemanticPreferenceEntity
import tech.yasintake23.jarvis.core.memory.TaskRecordEntity
import tech.yasintake23.jarvis.core.memory.WritingStyleEntity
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
fun MemoryManagerScreen(
    memoryRepository: MemoryRepository,
    onBack: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val coroutineScope = rememberCoroutineScope()

    val workingMemory by memoryRepository.workingMemory.collectAsState()
    val episodicTasks by memoryRepository.getAllTasks().collectAsState(initial = emptyList())
    val semanticPrefs by memoryRepository.getAllPreferences().collectAsState(initial = emptyList())
    val writingStyles by memoryRepository.getAllWritingStyles().collectAsState(initial = emptyList())

    var conversationInput by remember { mutableStateOf("") }
    var importStatus by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBackground)
    ) {
        // Screen Header
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "MEMORY MANAGER",
                color = JarvisCyan,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace
            )
            Text(
                text = "On-Device Working, Episodic, Semantic & Style Memory",
                color = TextSecondary,
                fontSize = 12.sp
            )
        }

        // Tabs
        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = DarkSurface,
            contentColor = JarvisCyan,
            indicator = { tabPositions ->
                TabRowDefaults.SecondaryIndicator(
                    modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                    color = JarvisCyan
                )
            }
        ) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Working", fontSize = 11.sp) })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Episodic", fontSize = 11.sp) })
            Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("Semantic", fontSize = 11.sp) })
            Tab(selected = selectedTab == 3, onClick = { selectedTab = 3 }, text = { Text("Style", fontSize = 11.sp) })
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            when (selectedTab) {
                0 -> {
                    // Working Memory
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("ACTIVE SCRATCHPAD", color = TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                            Button(
                                onClick = { memoryRepository.clearWorkingMemory() },
                                colors = ButtonDefaults.buttonColors(containerColor = DarkSurfaceVariant),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text("Clear Working Memory", color = DangerRed, fontSize = 11.sp)
                            }
                        }
                    }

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
                                    text = "Active Task ID: ${workingMemory.activeTaskId ?: "None (Idle)"}",
                                    color = TextPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Intent: ${workingMemory.currentAnalysis?.userIntent ?: "Awaiting input"}",
                                    color = TextSecondary,
                                    fontSize = 12.sp
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Execution Notes:",
                                    color = TextSecondary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                if (workingMemory.stepNotes.isEmpty()) {
                                    Text("No intermediate step observations in working memory.", color = TextMuted, fontSize = 11.sp)
                                } else {
                                    workingMemory.stepNotes.forEach { note ->
                                        Text("• $note", color = TextPrimary, fontSize = 11.sp, modifier = Modifier.padding(vertical = 2.dp))
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> {
                    // Episodic Task Memory
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("TASK HISTORY (${episodicTasks.size})", color = TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                            Button(
                                onClick = { coroutineScope.launch { memoryRepository.clearAllTasks() } },
                                colors = ButtonDefaults.buttonColors(containerColor = DarkSurfaceVariant),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text("Clear All", color = DangerRed, fontSize = 11.sp)
                            }
                        }
                    }

                    if (episodicTasks.isEmpty()) {
                        item {
                            Text("No past tasks recorded in Room database.", color = TextMuted, fontSize = 12.sp)
                        }
                    } else {
                        items(episodicTasks) { task ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, DarkBorder, RoundedCornerShape(10.dp)),
                                colors = CardDefaults.cardColors(containerColor = DarkSurface),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(text = task.userPrompt, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                        Text(text = "Intent: ${task.intent} • ${task.durationMs}ms", color = TextSecondary, fontSize = 11.sp)
                                        Text(
                                            text = "Status: ${task.status} | Replan Count: ${task.replanCount}",
                                            color = if (task.status == "COMPLETED") NeonGreen else DangerRed,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    IconButton(
                                        onClick = { coroutineScope.launch { memoryRepository.deleteTask(task.id) } }
                                    ) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete", tint = DangerRed)
                                    }
                                }
                            }
                        }
                    }
                }

                2 -> {
                    // Semantic Preferences
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("LEARNED PREFERENCES (${semanticPrefs.size})", color = TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                            Button(
                                onClick = {
                                    coroutineScope.launch {
                                        memoryRepository.savePreference("preferred_messaging_app", "APP_SELECTION", "com.google.android.apps.messaging")
                                        memoryRepository.savePreference("dark_mode_always", "SYSTEM", "true")
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = DarkSurfaceVariant),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text("+ Add Default Prefs", color = JarvisCyan, fontSize = 11.sp)
                            }
                        }
                    }

                    if (semanticPrefs.isEmpty()) {
                        item {
                            Text("No semantic user preferences saved. Click '+ Add Default Prefs' above.", color = TextMuted, fontSize = 12.sp)
                        }
                    } else {
                        items(semanticPrefs) { pref ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, DarkBorder, RoundedCornerShape(10.dp)),
                                colors = CardDefaults.cardColors(containerColor = DarkSurface),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(text = pref.key, color = JarvisCyan, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, fontFamily = FontFamily.Monospace)
                                        Text(text = "Value: ${pref.value}", color = TextPrimary, fontSize = 12.sp)
                                        Text(text = "Category: ${pref.category} • Confidence: ${pref.confidence}", color = TextSecondary, fontSize = 11.sp)
                                    }
                                    IconButton(
                                        onClick = { coroutineScope.launch { memoryRepository.deletePreference(pref.key) } }
                                    ) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete", tint = DangerRed)
                                    }
                                }
                            }
                        }
                    }
                }

                3 -> {
                    // Writing Style Memory & Conversation Export Ingestion
                    item {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, DarkBorder, RoundedCornerShape(12.dp)),
                            colors = CardDefaults.cardColors(containerColor = DarkSurfaceVariant),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(
                                    text = "USER-AUTHORIZED CONVERSATION INGESTION",
                                    color = TextPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Paste or import permitted conversation exports. JARVIS processes them in chunks on-device to learn personal communication tone.",
                                    color = TextSecondary,
                                    fontSize = 11.sp
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedTextField(
                                    value = conversationInput,
                                    onValueChange = { conversationInput = it },
                                    placeholder = { Text("Paste conversation sample lines here...", color = TextMuted) },
                                    modifier = Modifier.fillMaxWidth(),
                                    maxLines = 4,
                                    shape = RoundedCornerShape(8.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = JarvisCyan,
                                        unfocusedBorderColor = DarkBorder,
                                        focusedTextColor = TextPrimary,
                                        unfocusedTextColor = TextPrimary
                                    )
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Button(
                                    onClick = {
                                        if (conversationInput.isNotBlank()) {
                                            val text = conversationInput
                                            conversationInput = ""
                                            coroutineScope.launch {
                                                importStatus = "Processing chunks and generating compact summaries..."
                                                val ingested = memoryRepository.importConversationExport("Authorized Chat Export", text)
                                                importStatus = "Processed ${ingested.size} chunks into Writing Style Memory."
                                            }
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = JarvisCyan),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Icon(Icons.Default.FileUpload, contentDescription = null, tint = Color.Black, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Chunk & Learn Style", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                }
                                if (importStatus != null) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(text = importStatus!!, color = NeonGreen, fontSize = 11.sp)
                                }
                            }
                        }
                    }

                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("STYLE SAMPLES (${writingStyles.size})", color = TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                            Button(
                                onClick = { coroutineScope.launch { memoryRepository.clearAllWritingStyles() } },
                                colors = ButtonDefaults.buttonColors(containerColor = DarkSurfaceVariant),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text("Clear All", color = DangerRed, fontSize = 11.sp)
                            }
                        }
                    }

                    if (writingStyles.isEmpty()) {
                        item {
                            Text("No writing style chunks recorded yet.", color = TextMuted, fontSize = 12.sp)
                        }
                    } else {
                        items(writingStyles) { style ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, DarkBorder, RoundedCornerShape(10.dp)),
                                colors = CardDefaults.cardColors(containerColor = DarkSurface),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(text = style.sourceName, color = JarvisCyan, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                        Text(text = "Summary: ${style.summary}", color = TextPrimary, fontSize = 12.sp)
                                        Text(text = "Detected Tone: ${style.toneCharacteristics}", color = NeonGreen, fontSize = 11.sp)
                                    }
                                    IconButton(
                                        onClick = { coroutineScope.launch { memoryRepository.deleteWritingStyle(style.id) } }
                                    ) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete", tint = DangerRed)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
