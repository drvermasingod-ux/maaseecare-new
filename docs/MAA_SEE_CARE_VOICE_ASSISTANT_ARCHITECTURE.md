# Maa See Care – Advanced 4-Journey AI Voice Assistant Architecture

## 1. Overview & Modular Architecture

The Maa See Care voice companion implements **four independent, journey-aware AI Voice Assistants** sharing zero-trust user authentication (`FirebaseAuth` Google Sign-In via Jetpack `CredentialManager`) while enforcing strict isolation across care journeys, clinical safety boundaries, encrypted storage, and admin governance.

### Module Breakdown
1. **Models & Config (`data/model/VoiceAssistantModels.kt`, `CoreModels.kt`)**:
   - `JourneyType` (`PREGNANT`, `CONCEIVE`, `IVF_IUI`, `POSTPARTUM`)
   - `AssistantMemoryItem`, `HealthSummaryRecord`, `PersistedChatTurn`, `PendingRecordAction`
   - `AdminAiGovernanceConfig`, `JourneyAssistantConfig`, `AdminUsageAnalytics`, `AiModelOption` (`gemini-4-hydrogen`, `gemini-3.8-flash`, `gemini-3.5-flash-lite`)
2. **Deterministic Clinical Safety & Regulatory Guardrails (`core/MedicalSafetyEngine.kt`)**:
   - Pre-flight input evaluation (`assessUserInput`) BEFORE any AI network call:
     - **Emergency Symptom Escalation**: Detects red-flag symptoms in English, Hindi, and Hinglish across all 4 journeys (heavy bleeding, convulsions/seizures, severe headache/blurry vision, no fetal movement, OHSS bloating/oliguria, newborn lethargy/cyanosis/fever, self-harm), pauses routine chat, shows 108/112 + SOS guidance.
     - **PCPNDT Act Enforcement**: Strictly blocks prenatal fetal sex prediction/determination queries and outputs.
     - **Partner Privacy Gate**: Refuses exposing partner records unless `partnerSharingConsent && partnerAccessEnabled`.
     - **Ambiguity Detection**: Prompts a single focused clarification question when symptoms/requests are vague.
   - Post-output sanitization (`sanitizeAssistantOutput`):
     - Intercepts automated disease diagnostic claims, independent prescription/dosage edits, IVF/pregnancy success guarantees, unconsented partner names, and unverified DB save claims.
   - Explicit Confirmation Extraction (`extractPendingActionsAndCleanText`):
     - Converts proposed AI updates (`[[PROPOSE_UPDATE|...]]`) and deterministic medicine/appointment phrases into `PendingRecordAction` items requiring explicit user approval before writing to Firestore.
3. **AES-256-GCM Encrypted Local Vault (`core/LocalEncryptedVault.kt`)**:
   - Uses `AndroidKeyStore` hardware-backed 256-bit AES/GCM keys (plus pure JVM `InMemoryAesGcmCipher` for automated JVM tests).
   - Stores encrypted user-scoped offline bundles (`msc_vault_<uid>.enc`) containing consented memories and health summaries.
4. **4-Journey Knowledge Bases (`data/ai/JourneyAssistantKnowledgeBase.kt`)**:
   - Independent persona identities, focus areas, and clinical-safe instructions per journey (`PREGNANT`, `CONCEIVE`, `IVF_IUI`, `POSTPARTUM`).
   - Non-repeating check-in scheduler (`computeAnsweredTopicsToday`, `buildSmartCheckInPrompt`) ensures the assistant asks **one question at a time** and skips topics already logged today.
5. **Memory, Health Summaries & History Repository (`data/repository/AssistantMemoryAndSummaryRepository.kt`)**:
   - Strict UID scoping under `/users/{userId}/assistant_memories`, `/users/{userId}/health_summaries`, `/users/{userId}/assistant_conversations`.
   - `HealthSummaryGenerator` builds factual `DAILY`, `WEEKLY`, and `MONTHLY` summaries without fabricating clinical values.
   - `deleteAllAssistantHistoryAndMemory` wipes Firestore subcollections and local encrypted vault on user privacy request.
6. **Admin AI Governance Dashboard & Preferences (`core/FeaturePreferencesStore.kt`, `ui/screens/AdminAiDashboardScreen.kt`)**:
   - Independent controls for all 4 journeys (enabled toggle, voice toggle, OCR toggle, reminders toggle, membership gate, strictness, persona, language override).
   - Selectable Gemini primary/fallback models and live analytics telemetry.
7. **Voice, Permissions & Notification Scheduling (`core/ReminderNotificationHelper.kt`, `core/NetworkAndPermissionHelper.kt`)**:
   - Tap-to-speak `SpeechRecognizer` (strictly user-initiated — zero secret/continuous mic monitoring).
   - Offline state detection returns safe on-device guidance without faking live AI responses.
   - Exact daily check-in scheduling (`resolveDailySlotHourMinute`) + truthful `scheduledCheckInsOccurred` counter (only incremented when check-in actually runs).

## 2. Firestore Security Schema & Rules
Defined identically in `firebase-blueprint.json` and `firestore.rules`:
- `/users/{userId}/assistant_memories/{memoryId}` — owner read/write only (`userId == request.auth.uid`, `consented is bool`)
- `/users/{userId}/health_summaries/{summaryId}` — owner read/write only (`periodType in ['DAILY', 'WEEKLY', 'MONTHLY']`)
- `/users/{userId}/assistant_conversations/{msgId}` — owner read/write only (`role in ['USER', 'ASSISTANT', 'SYSTEM_ESCALATION']`)

## 3. Automated Testing
- `FourJourneyAssistantTest`: validates all 4 independent journey assistants, non-repeating check-ins, memory consent boundaries, partner privacy redaction, Daily/Weekly/Monthly summaries, Admin governance gates, AES-256-GCM encryption/wipe, and daily slot scheduling.
- `MedicalSafetyEvaluationTest`: validates emergency escalation, PCPNDT fetal sex protection, diagnosis/prescription/treatment blocking, IVF outcome guarantee prevention, unverified DB save claim guards, and explicit confirmation workflows.
