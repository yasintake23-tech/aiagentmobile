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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import tech.yasintake23.jarvis.core.voice.VoiceAssistantEngine
import tech.yasintake23.jarvis.core.voice.VoiceSettings
import tech.yasintake23.jarvis.ui.theme.DarkBackground
import tech.yasintake23.jarvis.ui.theme.DarkBorder
import tech.yasintake23.jarvis.ui.theme.DarkSurface
import tech.yasintake23.jarvis.ui.theme.DarkSurfaceVariant
import tech.yasintake23.jarvis.ui.theme.JarvisCyan
import tech.yasintake23.jarvis.ui.theme.TextPrimary
import tech.yasintake23.jarvis.ui.theme.TextSecondary

@Composable
fun VoiceSettingsScreen(
    voiceEngine: VoiceAssistantEngine?,
    onBack: () -> Unit
) {
    val currentSettings by voiceEngine?.voiceSettings?.collectAsState()
        ?: remember { mutableStateOf(VoiceSettings()) }

    var isTtsEnabled by remember(currentSettings) { mutableStateOf(currentSettings.isTtsEnabled) }
    var speechRate by remember(currentSettings) { mutableFloatStateOf(currentSettings.speechRate) }
    var pitch by remember(currentSettings) { mutableFloatStateOf(currentSettings.pitch) }
    var preferOffline by remember(currentSettings) { mutableStateOf(currentSettings.isOfflineSpeechPreferred) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBackground)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column {
            Text(
                text = "VOICE ASSISTANT",
                color = JarvisCyan,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace
            )
            Text(
                text = "Local Speech Synthesis & Recognition Parameters",
                color = TextSecondary,
                fontSize = 12.sp
            )
        }

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, DarkBorder, RoundedCornerShape(12.dp)),
            colors = CardDefaults.cardColors(containerColor = DarkSurface),
            shape = RoundedCornerShape(12.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Text-to-Speech Output", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        Text("Speak agent responses and action verification", color = TextSecondary, fontSize = 12.sp)
                    }
                    Switch(
                        checked = isTtsEnabled,
                        onCheckedChange = {
                            isTtsEnabled = it
                            voiceEngine?.updateSettings(currentSettings.copy(isTtsEnabled = it))
                        },
                        colors = SwitchDefaults.colors(checkedThumbColor = JarvisCyan)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Prefer Offline Speech Recognition", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        Text("Force on-device speech processing", color = TextSecondary, fontSize = 12.sp)
                    }
                    Switch(
                        checked = preferOffline,
                        onCheckedChange = {
                            preferOffline = it
                            voiceEngine?.updateSettings(currentSettings.copy(isOfflineSpeechPreferred = it))
                        },
                        colors = SwitchDefaults.colors(checkedThumbColor = JarvisCyan)
                    )
                }

                Column {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Speech Rate", color = TextSecondary, fontSize = 12.sp)
                        Text("${"%.2f".format(speechRate)}x", color = JarvisCyan, fontSize = 12.sp)
                    }
                    Slider(
                        value = speechRate,
                        onValueChange = {
                            speechRate = it
                            voiceEngine?.updateSettings(currentSettings.copy(speechRate = it))
                        },
                        valueRange = 0.5f..2.0f,
                        colors = SliderDefaults.colors(thumbColor = JarvisCyan, activeTrackColor = JarvisCyan)
                    )
                }

                Column {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Voice Pitch", color = TextSecondary, fontSize = 12.sp)
                        Text("${"%.2f".format(pitch)}x", color = JarvisCyan, fontSize = 12.sp)
                    }
                    Slider(
                        value = pitch,
                        onValueChange = {
                            pitch = it
                            voiceEngine?.updateSettings(currentSettings.copy(pitch = it))
                        },
                        valueRange = 0.5f..2.0f,
                        colors = SliderDefaults.colors(thumbColor = JarvisCyan, activeTrackColor = JarvisCyan)
                    )
                }

                Button(
                    onClick = { voiceEngine?.speak("JARVIS voice synthesis initialized and ready on-device.") },
                    colors = ButtonDefaults.buttonColors(containerColor = JarvisCyan),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.RecordVoiceOver, contentDescription = null, tint = Color.Black, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Test Voice Output", color = Color.Black, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
