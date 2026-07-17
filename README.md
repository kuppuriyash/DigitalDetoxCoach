# 🌱 AI Digital Detox Coach

A native Android application (Kotlin/Jetpack Compose) designed for a Cisco Ideathon submission. It reads on-device screen-time usage stats in real time, detects problematic cognitive and behavioral patterns, and serves gentle, psychology-grounded micro-interventions to restore digital well-being.

Unlike generic screen-time trackers that simply block apps or guilt-trip users, this app acts as a **supportive coach**, employing **pattern interrupts**, **guided breathing exercises**, and **reflective coaching prompts** powered by Google Gemini API (with a seamless offline local fallback).

---

## 🧠 Behavioral Psychology & Design Rationale

The app detects five unhealthy behavioral patterns, each mapped to a specific psychological trigger and addressed with a tailored intervention style:

1. **Doom Scroll Spiral**
   - *Behavior:* Continuous usage of a social or entertainment app for > 45 minutes, or a rapid series of increasingly longer sessions.
   - *Psychology:* Trapped in a dopamine-seeking feedback loop.
   - *Intervention:* Reflective, open-ended question ("Still finding what you're looking for?") combined with a 5-second guided breathing overlay to break the physical scrolling habit.

2. **Late Night Screen Spike**
   - *Behavior:* Sessions starting between 11:00 PM and 4:00 AM lasting longer than 15 minutes.
   - *Psychology:* Revenge bedtime procrastination, interfering with sleep hygiene and circadian rhythms.
   - *Intervention:* Warm, cozy wind-down nudge suggesting screen rest ("Rest is productive too. Your eyes and brain might thank you for setting the phone aside.").

3. **Compulsive Reopen Cycle**
   - *Behavior:* Re-launching the same app 5+ times in an hour with gaps under 3 minutes.
   - *Psychology:* Habitual muscle-memory triggers, opening apps unconsciously to fill micro-boredom.
   - *Intervention:* Mindful pause prompt ("Notice how quickly you came back? Let's take a 3-minute breather before jumping back in.").

4. **Attention Fragmentation (App Switching)**
   - *Behavior:* 8+ transitions between different apps within a rolling 10-minute window.
   - *Psychology:* Focus-hopping fatigue and cognitive scatter, reducing deep work capacity.
   - *Intervention:* Cognitive pause suggestion. Encourages focus grounding ("Jumping between apps can exhaust your attention. Try taking a screen-free breather.").

5. **Weekly Escalation Trend**
   - *Behavior:* Total weekly usage of a specific app increases by more than 40% compared to the previous week.
   - *Psychology:* Habitual drift.
   - *Intervention:* Reflection summary tone (non-nagging). Displays in logs to prompt mindful assessment ("Your usage of YouTube increased by 50% this week. Is there something on your mind?").

---

## 🛠️ Technology Stack & Permissions

- **Platform:** Android 8.0+ (minSdk 26, targetSdk 36)
- **Language:** Kotlin
- **UI Framework:** Jetpack Compose (Material 3)
- **Database:** Room (SQLite) for on-device persistence
- **Background Work:** WorkManager for periodic 15-minute background analytics
- **LLM Integration:** Google GenAI SDK (Gemini 1.5 Flash)
- **Permissions:**
  - `PACKAGE_USAGE_STATS` (Usage Access): Required to read raw foreground/background events.
  - `POST_NOTIFICATIONS` (Android 13+): Required for background coaching alerts.

*Data Privacy: All screen time analysis and pattern detection are performed entirely on-device. No usage data ever leaves the phone.*

---

## 📂 Project Architecture

```
DigitalDetoxCoach/
├── app/
│   ├── src/main/java/com/example/digitaldetoxcoach/
│   │   ├── data/
│   │   │   ├── UsageSession.kt            # Core session model
│   │   │   ├── AppCategoryMapper.kt        # Package category mapper
│   │   │   ├── UsageStatsRepository.kt    # Interacts with UsageStatsManager
│   │   │   └── local/
│   │   │       ├── AppDatabase.kt          # Room DB setup
│   │   │       ├── UsageSessionDao.kt      # DAO for usage logs
│   │   │       ├── UsageSessionEntity.kt   # Persistent session record
│   │   │       └── PatternResultDao.kt     # DAO for attention log
│   │   ├── detection/
│   │   │   ├── PatternResult.kt            # Model for detected behaviors
│   │   │   ├── PatternDetector.kt          # Orchestrator for all detectors
│   │   │   ├── DoomScrollDetector.kt       # Doom scroll rule
│   │   │   ├── LateNightSpikeDetector.kt   # Bedtime rule
│   │   │   ├── CompulsiveReopenDetector.kt # Reopening habit rule
│   │   │   ├── AppSwitchingFatigueDetector.kt # Focus fragmentation rule
│   │   │   └── EscalationTrendDetector.kt  # Week-over-week trend rule
│   │   ├── coaching/
│   │   │   ├── CoachingMessageGenerator.kt # Gemini API + local templating
│   │   │   └── InterventionScheduler.kt    # Cooldown & Notification delivery
│   │   ├── ui/
│   │   │   ├── dashboard/
│   │   │   │   ├── DashboardScreen.kt      # Today's stats & simulation panel
│   │   │   │   └── DashboardViewModel.kt
│   │   │   ├── patterns/
│   │   │   │   ├── PatternHistoryScreen.kt # Chronological Attention Log
│   │   │   │   └── PatternHistoryViewModel.kt
│   │   │   ├── coaching/
│   │   │   │   └── InterventionOverlay.kt  # guided breathing bubble overlay
│   │   │   └── permissions/
│   │   │       └── UsageAccessPermissionScreen.kt # Onboarding permission request
│   │   ├── worker/
│   │   │   └── UsagePollingWorker.kt       # WorkManager background worker
│   │   ├── MainActivity.kt                 # Handles navigation and overlays
│   │   ├── Navigation.kt                   # NavDisplay setup (Navigation 3)
│   │   └── NavigationKeys.kt
│   └── AndroidManifest.xml
├── build.gradle.kts
└── gradle.properties
```

---

## ⚙️ How to Build & Run

### 1. Requirements
- **JDK 17**
- **Android SDK Platform 36**
- **Android Studio (Ladybug or newer recommended)**

### 2. Build via Command Line
Run the Gradle wrapper to build the debug APK:
```bash
# Windows
.\gradlew.bat assembleDebug --no-configuration-cache

# Mac/Linux
./gradlew assembleDebug --no-configuration-cache
```

The output APK will be generated at:
`app/build/outputs/apk/debug/app-debug.apk`

---

## 🧪 Live Demo & Testing Instructions

To help judges evaluate all behavioral detections instantly without waiting for days of usage history, the app includes a **Developer Simulation Panel** directly in the Dashboard:

1. **Install and Open:** Run the app on an emulator or real device.
2. **Onboarding:** Grant the **Usage Access** and **Notifications** permissions.
3. **API Key (Optional):** Click the Settings gear icon in the top right to enter a Gemini API Key. (If left blank, the app will use pre-written templates).
4. **Expand Console:** Tap the **🛠️ Developer Simulation Console** card at the bottom of the Dashboard.
5. **Inject & Test:**
   - Tap **Doom Scroll**: Injects a 55-minute TikTok session.
   - Tap **Late Night**: Injects a session starting at 11:30 PM.
   - Tap **Compulsive Reopen**: Injects 5 quick launches of Twitter.
   - Tap **App Switching**: Injects 8 app switches in 8 minutes.
   - Tap **Weekly Escalation**: Injects a week-over-week YouTube usage spike.
6. **Experience the Intervention:**
   - The dashboard rings and category bars update instantly.
   - A background status bar notification fires.
   - The **Mindful Pause 🕊️** overlay opens, starting a **guided breathing ring** which pulses visually. A 5-second timer forces you to pause before unlocking the "Resume" button.
   - The trigger is logged in the **Attention Log** (accessible via the history icon in the top right) with detailed metrics and reflection notes.
