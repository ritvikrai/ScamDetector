# Scam Call Detector

An Android application that monitors audio input in real-time and alerts users when potential scam indicators are detected. Built with Clean Architecture principles, Jetpack Compose, and Hilt dependency injection.

## Features

- **Real-time Audio Monitoring**: Background service using Android's SpeechRecognizer for continuous speech-to-text conversion
- **Semantic Trigger Detection**: Weighted analysis system for detecting scam-related keywords and patterns
- **Full-Screen Alert**: Prominent red overlay with pulsing animation when threats are detected
- **Haptic Feedback**: Urgent vibration pattern to immediately get user attention
- **Configurable Sensitivity**: Four levels from Low to Maximum
- **Auto-start on Boot**: Optional automatic protection when device starts
- **Privacy-First**: All processing happens locally on-device

## Architecture

```
com.scamdetector/
├── di/                          # Dependency Injection (Hilt modules)
├── domain/
│   ├── model/                   # Domain models
│   │   ├── AnalysisResult.kt
│   │   ├── MonitoringState.kt
│   │   ├── TriggerPattern.kt
│   │   └── UserPreferences.kt
│   ├── repository/              # Repository interfaces
│   │   ├── PreferencesRepository.kt
│   │   └── TriggerRepository.kt
│   └── usecase/                 # Business logic
│       └── AnalyzeSpeechUseCase.kt
├── data/
│   └── repository/              # Repository implementations
│       ├── PreferencesRepositoryImpl.kt
│       └── TriggerRepositoryImpl.kt
├── service/
│   └── AudioMonitorService.kt   # Foreground service for audio monitoring
├── receiver/
│   └── BootReceiver.kt          # Boot completed receiver
└── presentation/
    ├── theme/
    │   └── Theme.kt
    ├── main/
    │   ├── MainActivity.kt
    │   ├── MainViewModel.kt
    │   └── MainScreen.kt
    └── alert/
        └── ScamAlertActivity.kt  # Full-screen scam alert
```

## Monitored Trigger Words

### Primary Triggers (Immediate Alert)
| Trigger | Variations |
|---------|-----------|
| **Urgent** | urgent, emergency, immediately, right now, act fast |
| **Wire Transfer** | wire transfer, wire money, bank transfer, transfer funds |
| **Gift Card** | gift card, iTunes card, Google Play card, Amazon card, prepaid card |
| **Bail** | bail, bail money, jail, arrested, police custody |

### Secondary Triggers
- Money transfer services (Western Union, MoneyGram, Zelle, Venmo)
- Cryptocurrency mentions
- Government impersonation (IRS, Social Security)
- Threats (arrest warrant, legal action)
- Tech support scams
- Prize/lottery scams
- Family emergency scenarios

## Requirements

- Android 8.0 (API 26) or higher
- Microphone permission
- Notification permission (Android 13+)
- Overlay permission (for full-screen alerts)

## Building

### Prerequisites
- Android Studio Hedgehog or later
- JDK 17
- Android SDK 34

### Build Commands
```bash
# Debug build
./gradlew assembleDebug

# Release build
./gradlew assembleRelease

# Run tests
./gradlew test
```

### Open in Android Studio
1. Clone the repository
2. Open Android Studio
3. Select "Open an existing project"
4. Navigate to `/Users/ritvikkumarrai/ScamDetector`
5. Let Gradle sync complete
6. Run on device or emulator

## Usage

1. **Launch** the app and grant all requested permissions
2. **Enable overlay permission** when redirected to system settings
3. **Tap "Start Protection"** to begin audio monitoring
4. The service runs in background with a persistent notification
5. Use **"Test Alert"** to preview the warning screen
6. Configure **sensitivity level** in settings based on your needs

## Configuration Options

| Setting | Description |
|---------|-------------|
| **Sensitivity** | Low / Balanced / High / Maximum - controls alert threshold |
| **Vibration** | Enable/disable haptic feedback on alerts |
| **Auto-start** | Automatically start protection when device boots |

## Technical Details

### Speech Recognition
- Uses Android's built-in `SpeechRecognizer` API
- Continuous listening with automatic restart
- Partial results for real-time analysis
- Configurable silence timeouts

### Analysis Engine
- Weighted scoring system for triggers
- Compound phrase detection (e.g., "don't tell anyone" + "send money")
- Context accumulation over conversation
- Confidence decay for time-sensitivity

### Alert System
- Full-screen overlay with `SYSTEM_ALERT_WINDOW`
- Shows on lock screen via `setShowWhenLocked`
- Wakeform vibration pattern: `500ms-200ms-500ms-200ms-1000ms`
- Displays detected triggers and recent transcript

## Privacy

- **100% Local Processing**: All speech recognition and analysis happens on-device
- **No External Servers**: No audio or transcripts are transmitted anywhere
- **No Data Storage**: Transcripts are kept only in memory during active sessions
- **Minimal Permissions**: Only requests what's necessary for functionality

## License

MIT License - See LICENSE file for details

## Contributing

1. Fork the repository
2. Create a feature branch
3. Make your changes with tests
4. Submit a pull request

## Disclaimer

This application is designed to help detect potential scam calls but should not be relied upon as the sole protection against fraud. Always exercise caution with unsolicited calls and never provide personal or financial information to unknown callers.
