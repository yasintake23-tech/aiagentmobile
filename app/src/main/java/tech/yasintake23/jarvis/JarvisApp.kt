package tech.yasintake23.jarvis

import android.app.Application
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import tech.yasintake23.jarvis.core.accessibility.AccessibilityExecutionEngine
import tech.yasintake23.jarvis.core.agents.AnalystAgent
import tech.yasintake23.jarvis.core.agents.OperatorAgent
import tech.yasintake23.jarvis.core.agents.PlannerAgent
import tech.yasintake23.jarvis.core.domain.AgentRole
import tech.yasintake23.jarvis.core.memory.JarvisDatabase
import tech.yasintake23.jarvis.core.memory.MemoryRepository
import tech.yasintake23.jarvis.core.model.GgufRuntime
import tech.yasintake23.jarvis.core.model.LiteRtRuntime
import tech.yasintake23.jarvis.core.model.ModelSessionManager
import tech.yasintake23.jarvis.core.model.SafModelImporter
import tech.yasintake23.jarvis.core.model.VisionRuntime
import tech.yasintake23.jarvis.core.orchestrator.AgentOrchestrator
import tech.yasintake23.jarvis.core.security.EmergencyStopManager
import tech.yasintake23.jarvis.core.voice.VoiceAssistantEngine

class JarvisApp : Application() {

    lateinit var database: JarvisDatabase
        private set

    lateinit var memoryRepository: MemoryRepository
        private set

    lateinit var modelSessionManager: ModelSessionManager
        private set

    lateinit var safModelImporter: SafModelImporter
        private set

    lateinit var accessibilityEngine: AccessibilityExecutionEngine
        private set

    lateinit var emergencyStopManager: EmergencyStopManager
        private set

    lateinit var voiceAssistantEngine: VoiceAssistantEngine
        private set

    lateinit var orchestrator: AgentOrchestrator
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onCreate() {
        super.onCreate()

        // Initialize Core Dependencies
        database = JarvisDatabase.getInstance(this)
        memoryRepository = MemoryRepository(database)

        val ggufRuntime = GgufRuntime()
        val liteRtRuntime = LiteRtRuntime()
        val visionRuntime = VisionRuntime()

        modelSessionManager = ModelSessionManager(ggufRuntime, liteRtRuntime, visionRuntime)
        safModelImporter = SafModelImporter(this, ggufRuntime, liteRtRuntime, visionRuntime)
        accessibilityEngine = AccessibilityExecutionEngine(this)
        emergencyStopManager = EmergencyStopManager()
        voiceAssistantEngine = VoiceAssistantEngine(this)

        orchestrator = AgentOrchestrator(
            modelSessionManager = modelSessionManager,
            analystAgent = AnalystAgent(),
            plannerAgent = PlannerAgent(),
            operatorAgent = OperatorAgent(visionRuntime),
            accessibilityEngine = accessibilityEngine,
            memoryRepository = memoryRepository,
            emergencyStopManager = emergencyStopManager,
            voiceEngine = voiceAssistantEngine
        )

        // Initialize sample models and default semantic preferences in background
        appScope.launch {
            try {
                // Initialize default 3 agent sample models so the app works offline out of the box
                val analystModel = safModelImporter.createLocalSampleModel("Qwen2.5-0.5B-Instruct", AgentRole.ANALYST)
                val plannerModel = safModelImporter.createLocalSampleModel("Gemma-2-2B-it", AgentRole.PLANNER)
                val operatorModel = safModelImporter.createLocalSampleModel("JARVIS-Vision-Screen", AgentRole.OPERATOR)

                modelSessionManager.assignModelToRole(AgentRole.ANALYST, analystModel)
                modelSessionManager.assignModelToRole(AgentRole.PLANNER, plannerModel)
                modelSessionManager.assignModelToRole(AgentRole.OPERATOR, operatorModel)

                // Populate default semantic preferences
                memoryRepository.savePreference("preferred_messaging_app", "COMMUNICATIONS", "com.google.android.apps.messaging")
                memoryRepository.savePreference("dark_mode", "SYSTEM", "true")
            } catch (_: Exception) {}
        }
    }
}
