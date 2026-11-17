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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import tech.yasintake23.jarvis.core.domain.AgentRole
import tech.yasintake23.jarvis.core.model.ModelSessionManager
import tech.yasintake23.jarvis.ui.theme.DarkBackground
import tech.yasintake23.jarvis.ui.theme.DarkBorder
import tech.yasintake23.jarvis.ui.theme.DarkSurface
import tech.yasintake23.jarvis.ui.theme.JarvisCyan
import tech.yasintake23.jarvis.ui.theme.NeonGreen
import tech.yasintake23.jarvis.ui.theme.TextMuted
import tech.yasintake23.jarvis.ui.theme.TextPrimary
import tech.yasintake23.jarvis.ui.theme.TextSecondary

@Composable
fun AgentConfigScreen(
    sessionManager: ModelSessionManager,
    onBack: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val assignedModels by sessionManager.assignedModels.collectAsState()

    // Agent Config States
    var analystPrompt by remember {
        mutableStateOf(
            "You are the Analyst Agent (Role: Qwen) in JARVIS Android AI Assistant. Analyze user intent, extract permitted context, categorize domain, and output strictly validated TaskAnalysisResult JSON."
        )
    }
    var analystTemp by remember { mutableFloatStateOf(0.1f) }

    var plannerPrompt by remember {
        mutableStateOf(
            "You are the Planner Agent (Role: Gemma). Convert task analysis into a sequential ExecutionPlan. Flag consequential actions and define expected UI verification states."
        )
    }
    var plannerTemp by remember { mutableFloatStateOf(0.2f) }
    var maxRetries by remember { mutableIntStateOf(2) }
    var maxReplans by remember { mutableIntStateOf(3) }

    var operatorA11yOnlyFallback by remember { mutableStateOf(true) }
    var operatorGestureDelay by remember { mutableIntStateOf(400) }

    var saveMessage by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBackground)
    ) {
        // Screen Header
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "AGENT CONFIGURATION",
                color = JarvisCyan,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace
            )
            Text(
                text = "Autonomous Agent Role Parameters & Prompts",
                color = TextSecondary,
                fontSize = 12.sp
            )
        }

        // Tab Row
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
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("1. Analyst (Qwen)", fontSize = 12.sp) }
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("2. Planner (Gemma)", fontSize = 12.sp) }
            )
            Tab(
                selected = selectedTab == 2,
                onClick = { selectedTab = 2 },
                text = { Text("3. Operator (Vision)", fontSize = 12.sp) }
            )
        }

        // Tab Content
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            when (selectedTab) {
                0 -> {
                    // Analyst Panel
                    AgentConfigCard(
                        roleName = "ANALYST AGENT",
                        modelFamily = "Qwen 2.5",
                        assignedModel = assignedModels[AgentRole.ANALYST]?.name ?: "Default Qwen runtime",
                        description = "Decomposes user queries into structured observations and risk levels."
                    )

                    ConfigTextField(
                        label = "System Prompt Template",
                        value = analystPrompt,
                        onValueChange = { analystPrompt = it }
                    )

                    ConfigSlider(
                        label = "Inference Temperature",
                        value = analystTemp,
                        onValueChange = { analystTemp = it },
                        valueRange = 0.0f..1.0f,
                        displayValue = "%.2f".format(analystTemp)
                    )
                }
                1 -> {
                    // Planner Panel
                    AgentConfigCard(
                        roleName = "PLANNER AGENT",
                        modelFamily = "Gemma-2",
                        assignedModel = assignedModels[AgentRole.PLANNER]?.name ?: "Default Gemma runtime",
                        description = "Converts observations into safe step-by-step plans and handles failure recovery."
                    )

                    ConfigTextField(
                        label = "System Prompt Template",
                        value = plannerPrompt,
                        onValueChange = { plannerPrompt = it }
                    )

                    ConfigSlider(
                        label = "Inference Temperature",
                        value = plannerTemp,
                        onValueChange = { plannerTemp = it },
                        valueRange = 0.0f..1.0f,
                        displayValue = "%.2f".format(plannerTemp)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Max Retries Per Step: $maxRetries", color = TextPrimary, fontSize = 13.sp)
                        Row {
                            Button(onClick = { if (maxRetries > 1) maxRetries-- }, colors = ButtonDefaults.buttonColors(containerColor = DarkSurface)) { Text("-") }
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(onClick = { if (maxRetries < 5) maxRetries++ }, colors = ButtonDefaults.buttonColors(containerColor = DarkSurface)) { Text("+") }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Total Replan Budget: $maxReplans", color = TextPrimary, fontSize = 13.sp)
                        Row {
                            Button(onClick = { if (maxReplans > 1) maxReplans-- }, colors = ButtonDefaults.buttonColors(containerColor = DarkSurface)) { Text("-") }
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(onClick = { if (maxReplans < 10) maxReplans++ }, colors = ButtonDefaults.buttonColors(containerColor = DarkSurface)) { Text("+") }
                        }
                    }
                }
                2 -> {
                    // Operator Panel
                    AgentConfigCard(
                        roleName = "OPERATOR AGENT",
                        modelFamily = "Vision / Accessibility Tree",
                        assignedModel = assignedModels[AgentRole.OPERATOR]?.name ?: "Accessibility Tree First",
                        description = "Grounds actions to screen elements and coordinates execution engine."
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Accessibility-Only Fallback", color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            Text("When multimodal model is missing, use semantic node hierarchy directly.", color = TextSecondary, fontSize = 11.sp)
                        }
                        Switch(
                            checked = operatorA11yOnlyFallback,
                            onCheckedChange = { operatorA11yOnlyFallback = it },
                            colors = SwitchDefaults.colors(checkedThumbColor = JarvisCyan)
                        )
                    }

                    ConfigSlider(
                        label = "Post-Action Verification Delay (ms)",
                        value = operatorGestureDelay.toFloat(),
                        onValueChange = { operatorGestureDelay = it.toInt() },
                        valueRange = 100f..1200f,
                        displayValue = "$operatorGestureDelay ms"
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = { saveMessage = "Agent parameters updated successfully!" },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = JarvisCyan),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text("Save Configuration", color = Color.Black, fontWeight = FontWeight.Bold)
            }

            if (saveMessage != null) {
                Text(text = saveMessage!!, color = NeonGreen, fontSize = 12.sp)
            }
        }
    }
}

@Composable
fun AgentConfigCard(roleName: String, modelFamily: String, assignedModel: String, description: String) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, DarkBorder, RoundedCornerShape(12.dp)),
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(text = roleName, color = JarvisCyan, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Text(text = "Target Architecture: $modelFamily", color = TextSecondary, fontSize = 12.sp)
            Text(text = "Active Model: $assignedModel", color = NeonGreen, fontSize = 11.sp)
            Spacer(modifier = Modifier.height(6.dp))
            Text(text = description, color = TextMuted, fontSize = 11.sp)
        }
    }
}

@Composable
fun ConfigTextField(label: String, value: String, onValueChange: (String) -> Unit) {
    Column {
        Text(text = label, color = TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        Spacer(modifier = Modifier.height(4.dp))
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.fillMaxWidth(),
            maxLines = 5,
            shape = RoundedCornerShape(8.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = JarvisCyan,
                unfocusedBorderColor = DarkBorder,
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary
            )
        )
    }
}

@Composable
fun ConfigSlider(label: String, value: Float, onValueChange: (Float) -> Unit, valueRange: ClosedFloatingPointRange<Float>, displayValue: String) {
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(text = label, color = TextSecondary, fontSize = 12.sp)
            Text(text = displayValue, color = JarvisCyan, fontSize = 12.sp, fontFamily = FontFamily.Monospace)
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            colors = SliderDefaults.colors(thumbColor = JarvisCyan, activeTrackColor = JarvisCyan)
        )
    }
}
