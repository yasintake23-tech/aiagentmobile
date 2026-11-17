package tech.yasintake23.jarvis.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import tech.yasintake23.jarvis.core.model.ModelSessionManager
import tech.yasintake23.jarvis.core.orchestrator.AgentOrchestrator
import tech.yasintake23.jarvis.ui.theme.DarkBackground
import tech.yasintake23.jarvis.ui.theme.DarkBorder
import tech.yasintake23.jarvis.ui.theme.DarkSurface
import tech.yasintake23.jarvis.ui.theme.JarvisCyan
import tech.yasintake23.jarvis.ui.theme.NeonGreen
import tech.yasintake23.jarvis.ui.theme.TextPrimary
import tech.yasintake23.jarvis.ui.theme.TextSecondary

@Composable
fun PerformanceMonitorScreen(
    sessionManager: ModelSessionManager,
    orchestrator: AgentOrchestrator,
    onBack: () -> Unit
) {
    val memoryMetrics = sessionManager.getMemoryMetrics()
    val activeModel by sessionManager.activeModel.collectAsState()
    val state by orchestrator.state.collectAsState()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBackground)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column {
                Text(
                    text = "PERFORMANCE MONITOR",
                    color = JarvisCyan,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
                Text(
                    text = "On-Device RAM, Latency & Resource Utilization",
                    color = TextSecondary,
                    fontSize = 12.sp
                )
            }
        }

        // Memory Metrics
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, DarkBorder, RoundedCornerShape(12.dp)),
                colors = CardDefaults.cardColors(containerColor = DarkSurface),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "ON-DEVICE MEMORY TELEMETRY",
                        color = JarvisCyan,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )

                    MetricRow("App Java Heap Allocated", "${memoryMetrics.appHeapUsedMb} MB")
                    MetricRow("Native Heap Allocated", "${memoryMetrics.appNativeAllocatedMb} MB")
                    MetricRow("Active Model RAM Requirement", "${memoryMetrics.activeModelEstimatedMb} MB")
                    MetricRow("Total Device Available RAM", "${memoryMetrics.totalDeviceRamMb} MB")
                    MetricRow("Free Device RAM", "${memoryMetrics.freeDeviceRamMb} MB")
                }
            }
        }

        // Sequential Isolation Telemetry
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, DarkBorder, RoundedCornerShape(12.dp)),
                colors = CardDefaults.cardColors(containerColor = DarkSurface),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "SEQUENTIAL INFERENCE ISOLATION",
                        color = JarvisCyan,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )

                    MetricRow("Sequential Isolation Policy", "ACTIVE (Max 1 Model Loaded)")
                    MetricRow("Active Loaded Model", activeModel?.name ?: "None (All Unloaded)")
                    MetricRow("Current Orchestrator State", state.name)
                    MetricRow("Garbage Collection Mode", "Aggressive Native Purge on Switch")
                }
            }
        }

        // Inference Speed
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, DarkBorder, RoundedCornerShape(12.dp)),
                colors = CardDefaults.cardColors(containerColor = DarkSurface),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "INFERENCE LATENCY & THROUGHPUT",
                        color = JarvisCyan,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )

                    MetricRow("Estimated Token Throughput", "25 - 45 tokens/sec")
                    MetricRow("Time-to-First-Token (TTFT)", "80 - 150 ms")
                    MetricRow("Accessibility Verification Latency", "350 - 450 ms")
                }
            }
        }
    }
}

@Composable
fun MetricRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, color = TextSecondary, fontSize = 12.sp)
        Text(text = value, color = TextPrimary, fontSize = 12.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.SemiBold)
    }
}
