package tech.yasintake23.jarvis.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Accessibility
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Dangerous
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import tech.yasintake23.jarvis.core.domain.AgentState
import tech.yasintake23.jarvis.core.orchestrator.AgentOrchestrator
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
fun DashboardScreen(
    orchestrator: AgentOrchestrator,
    onNavigate: (String) -> Unit
) {
    val agentState by orchestrator.state.collectAsState()
    val activeRole by orchestrator.activeRole.collectAsState()
    val currentPlan by orchestrator.currentPlan.collectAsState()
    val logs by orchestrator.logs.collectAsState()

    var promptInput by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBackground)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Header with Status Badge & Emergency Stop
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "PROJECT JARVIS",
                        color = JarvisCyan,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 2.sp,
                        fontFamily = FontFamily.Monospace
                    )
                    Text(
                        text = "Native Multi-Agent Android Assistant",
                        color = TextSecondary,
                        fontSize = 12.sp
                    )
                }

                // Emergency Stop Button
                Button(
                    onClick = { orchestrator.emergencyStop() },
                    colors = ButtonDefaults.buttonColors(containerColor = DangerRed),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Dangerous,
                        contentDescription = "Emergency Stop",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "STOP",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }
            }
        }

        // 2. Active Agent Status Banner
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, DarkBorder, RoundedCornerShape(12.dp)),
                colors = CardDefaults.cardColors(containerColor = DarkSurface),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(
                                    when (agentState) {
                                        AgentState.IDLE -> NeonGreen
                                        AgentState.COMPLETED -> NeonGreen
                                        AgentState.FAILED -> DangerRed
                                        AgentState.WAITING_FOR_APPROVAL -> AmberWarning
                                        else -> JarvisCyan
                                    }
                                )
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "STATE: ${agentState.name}",
                                color = TextPrimary,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp
                            )
                            Text(
                                text = activeRole?.displayName ?: "All Agents Idle (Sequential Standby)",
                                color = TextSecondary,
                                fontSize = 12.sp
                            )
                        }
                    }

                    if (agentState != AgentState.IDLE && agentState != AgentState.COMPLETED && agentState != AgentState.FAILED) {
                        Button(
                            onClick = { onNavigate("task_monitor") },
                            colors = ButtonDefaults.buttonColors(containerColor = DarkSurfaceVariant),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text("Monitor", color = JarvisCyan, fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        // 3. Command Input Bar
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, DarkBorder, RoundedCornerShape(12.dp)),
                colors = CardDefaults.cardColors(containerColor = DarkSurface),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = "COMMAND DISPATCH",
                        color = TextSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = promptInput,
                            onValueChange = { promptInput = it },
                            placeholder = { Text("Ask JARVIS to inspect, plan, or interact...", color = TextMuted) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(8.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = JarvisCyan,
                                unfocusedBorderColor = DarkBorder,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary
                            ),
                            singleLine = true
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        IconButton(
                            onClick = {
                                if (promptInput.isNotBlank()) {
                                    val query = promptInput
                                    promptInput = ""
                                    orchestrator.startTask(query)
                                    onNavigate("task_monitor")
                                }
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(JarvisCyan)
                        ) {
                            Icon(Icons.Default.Send, contentDescription = "Execute", tint = Color.Black)
                        }
                    }
                }
            }
        }

        // 4. Quick Navigation Matrix
        item {
            Text(
                text = "SUBSYSTEM CONTROLS",
                color = TextSecondary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace
            )
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    DashboardNavCard(
                        title = "Model Manager",
                        subtitle = "GGUF / LiteRT Importer",
                        icon = Icons.Default.Memory,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigate("model_manager") }
                    )
                    DashboardNavCard(
                        title = "Agent Config",
                        subtitle = "Qwen / Gemma / Vision",
                        icon = Icons.Default.Tune,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigate("agent_config") }
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    DashboardNavCard(
                        title = "Task Monitor",
                        subtitle = "Live Execution Pipeline",
                        icon = Icons.Default.Analytics,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigate("task_monitor") }
                    )
                    DashboardNavCard(
                        title = "Memory Subsystem",
                        subtitle = "Episodic & Preferences",
                        icon = Icons.Default.Psychology,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigate("memory_manager") }
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    DashboardNavCard(
                        title = "Accessibility",
                        subtitle = "Screen Tree & Gestures",
                        icon = Icons.Default.Accessibility,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigate("accessibility") }
                    )
                    DashboardNavCard(
                        title = "Performance",
                        subtitle = "RAM & Latency Telemetry",
                        icon = Icons.Default.Speed,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigate("performance") }
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    DashboardNavCard(
                        title = "Voice Assistant",
                        subtitle = "TTS & Speech Recognition",
                        icon = Icons.Default.RecordVoiceOver,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigate("voice_settings") }
                    )
                    DashboardNavCard(
                        title = "System Logs",
                        subtitle = "Traces & Diagnostics",
                        icon = Icons.Default.Terminal,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigate("logs") }
                    )
                }
            }
        }

        // 5. Recent Diagnostics Feed
        item {
            Text(
                text = "RECENT TRACE EVENTS",
                color = TextSecondary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace
            )
        }

        val recentLogs = logs.takeLast(4).reversed()
        if (recentLogs.isEmpty()) {
            item {
                Text(
                    text = "No active tasks recorded yet. Issue a command to start local inference.",
                    color = TextMuted,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            }
        } else {
            items(recentLogs) { log ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, DarkBorder, RoundedCornerShape(8.dp)),
                    colors = CardDefaults.cardColors(containerColor = DarkSurface),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "[${log.state.name}]",
                            color = if (log.isError) DangerRed else JarvisCyan,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = log.message,
                            color = TextPrimary,
                            fontSize = 12.sp,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun DashboardNavCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier
            .border(1.dp, DarkBorder, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(DarkSurfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = title, tint = JarvisCyan, modifier = Modifier.size(20.dp))
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(text = title, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Text(text = subtitle, color = TextSecondary, fontSize = 11.sp, maxLines = 1)
            }
        }
    }
}
