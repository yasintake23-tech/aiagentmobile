# Project JARVIS — Native Local Multi-Agent Android Assistant

**JARVIS** is a native, privacy-first Android AI assistant built in Kotlin and Jetpack Compose. All AI inference runs locally on the device without mandatory cloud APIs, enforcing strict user privacy and on-device data sovereignty.

---

## 🏛 Three Independent Agent Roles

JARVIS coordinates three specialized local models using a **Sequential Model Execution Pipeline**:

```
[User Request] 
      │
      ▼
┌────────────────────────────────────────────────────────┐
│  1. Analyst Agent — Qwen                               │
│     • Understands intent & decomposes user request     │
│     • Extracts permitted local context                 │
│     • Emits structured TaskAnalysisResult JSON         │
│     • Classifies safety risk: SAFE, SENSITIVE, HIGH    │
└────────────────────────────────────────────────────────┘
      │ (Unload Qwen, Purge Native Memory)
      ▼
┌────────────────────────────────────────────────────────┐
│  2. Planner Agent — Gemma                              │
│     • Converts observations into executable PlanSteps  │
│     • Evaluates expected UI states                     │
│     • Handles failure recovery and replanning (max 3)  │
│     • Emits structured ExecutionPlan JSON              │
└────────────────────────────────────────────────────────┘
      │ (Unload Gemma, Purge Native Memory)
      ▼
┌────────────────────────────────────────────────────────┐
│  3. Operator Agent — Vision & Accessibility Grounding  │
│     • Inspects Android active window accessibility tree│
│     • Grounding: maps plan steps to exact node IDs     │
│     • Falls back to touch gestures / visual context    │
│     • Accessibility-only mode when multimodal missing  │
│     • Emits structured UiAction                        │
└────────────────────────────────────────────────────────┘
      │
      ▼
┌────────────────────────────────────────────────────────┐
│  Accessibility Execution Engine                        │
│     • Direct node interaction (ACTION_CLICK, SET_TEXT) │
│     • Gesture dispatch fallback                        │
│     • Outcome verification (pre/post screen diffing)   │
└────────────────────────────────────────────────────────┘
```

---

## ⚡ Sequential Model Execution & RAM Protection

Android processes have strict heap and native RAM limits (typically 2GB–4GB). Loading multiple 0.5B–2B LLM models simultaneously causes instant process termination by the Android LMK (Low Memory Killer).

JARVIS solves this via `ModelSessionManager`:
1. **Isolated Lifecycles**: Only **ONE** model runtime is loaded into native memory at any time.
2. **Context Preservation**: Agent outputs are serialized to structured Room/Kotlinx entities in `WorkingMemory` before unmapping.
3. **Aggressive Native Purge**: Calling `unload()` frees native GGML/LiteRT context handles and forces garbage collection before loading the next agent's weights.

---

## 🛡 Safety & Security Guardrails

- **Explicit Consequential Action Approval**: Actions involving messaging (SMS, WhatsApp), financial transactions (Google Wallet, PayPal, banking apps), file deletions, or system changes force the orchestrator into `WAITING_FOR_APPROVAL` state with an interactive approval card.
- **Persistent Emergency Stop**: Accessible from the UI header and quick-action bar, immediately aborting all active coroutines, stopping gesture dispatch, and unloading models.
- **Privacy Guard**: Password fields (`isPassword = true`), PIN pads, and authentication tokens are automatically masked and never persisted or fed into model contexts.
- **Zero Shell Commands**: The execution engine strictly prohibits executing unrestricted shell/root commands.

---

## 📱 User Interface (10 Core Panels)

Built with a modern dark-themed Jetpack Compose UI (Deep Space `#0B0E14` and Jarvis Cyan `#00E5FF`):

1. **Dashboard**: System health status, active agent badge, emergency stop button, prompt dispatch bar, recent diagnostics feed.
2. **Model Manager**: Storage Access Framework (`.gguf`, `.task`, `.bin`) file importer, format & size inspection, compatibility evaluation, sequential RAM load indicator, role assigner.
3. **Agent Configuration**: Tabbed panels for Analyst (Qwen), Planner (Gemma), Operator (Vision), customizable system prompts, temperature sliders, retry/replan budgets.
4. **Live Task Monitor**: Real-time state machine visualizer (`IDLE` ➔ `ANALYZING` ➔ `PLANNING` ➔ `OBSERVING` ➔ `EXECUTING` ➔ `VERIFYING` ➔ `COMPLETED`), streaming token terminal, step progress checklist.
5. **Action Approval Screen**: Interactive authorization dialog for sensitive operations with consequence explanations.
6. **Memory Manager**: 4-tab memory browser (Working Memory scratchpad, Episodic Task database, Semantic Preferences, Writing Style Chunker & Summarizer) with full review and deletion controls.
7. **Voice Settings**: Text-to-Speech rate/pitch sliders, offline speech recognition preference, voice synthesis tester.
8. **Accessibility Permissions**: Service status check, step-by-step onboarding guide, direct intent shortcut to Android Accessibility Settings, live screen tree inspector.
9. **Performance Monitor**: Telemetry dashboard reporting Java heap, native allocated memory, active model footprint, tokens/sec, and verification latency.
10. **System Logs & Diagnostics**: Real-time trace events with severity filters (Errors vs All) and diagnostics export.

---

## 🧪 Testing & Verification

The project includes an end-to-end vertical slice test suite:

```bash
./gradlew testDebugUnitTest
```

### Verified Test Cases:
- `test1_ImportAndValidateCompatibleQwenModel`: Validates GGUF container parsing, magic bytes, version, tensor count, and RAM estimation.
- `test2_RunOfflineAnalystInferenceAndProduceStructuredObservation`: Runs offline Qwen task analysis request and parses validated `TaskAnalysisResult` JSON.
- `test3_SequentialModelSwitchingBetweenQwenAndGemma`: Verifies sequential model swapping, ensuring inactive models are unloaded and RAM freed.
- `test4_OperatorAgentGroundsStepToAccessibilityTree`: Traverses accessibility node tree and grounds high-level goals into approved `UiAction.Click` on target node.
- `test5_ActionSafetyEvaluatorInterceptsHighRiskOperations`: Verifies high-risk payment and messaging actions are intercepted and require approval.
- `test6_AccessibilityTreeTokenEfficientFormatting`: Verifies compact, token-efficient node tree representation.

---

## 🔨 Building the Project

```bash
# Set Android SDK environment variables
export ANDROID_HOME=/home/antigravity/android-sdk
export PATH=$ANDROID_HOME/cmdline-tools/latest/bin:$ANDROID_HOME/platform-tools:$PATH

# Run unit tests
./gradlew testDebugUnitTest

# Assemble Debug APK
./gradlew assembleDebug

# Output APK location:
# app/build/outputs/apk/debug/app-debug.apk
```
