# 📱 Affirmation Reminder - Enhanced Edition

**A professionally crafted Android app with universal compatibility (Android 7.0+) and full affirmation management.**

## ✨ Key Features

### Universal Android Support
✅ Works on **Samsung, Pixel, Xiaomi, OnePlus, Nothing Phone**, and all Android 7.0+ devices  
✅ Adaptive light/dark theme for all screen sizes  
✅ Google Material Design 3 compliant  

### Affirmation Manager (Edit/Delete/Add)
➕ **Add** new affirmations directly in-app  
✏️ **Edit** existing affirmations  
🗑️ **Delete** unwanted affirmations  
📥 **Import** from clipboard or text file  
📤 **Export** all your affirmations  

### Smart Reminder System
🔔 **30-minute reminders** with intelligent shuffling  
🔄 **No duplicates within hours** - same affirmation won't repeat in an hour  
🌙 **Bedtime mode** - pauses automatically 10 PM to 7 AM  
⏸️ **Custom pause options** - day, hours, temporary, or resume  

### Nothing Phone (1) Optimized
🎨 Green accent theme matching Nothing's aesthetic  
📱 Clean, minimalist interface  
⚡ Lightweight and fast  

## 📂 Project Structure

```
nothing-phone-affirmations/
├── README.md              # Project showcase
├── App/                   # Original simple version
├── enhanced-src/          # ✨ NEW Enhanced Edition
│   ├── ui/
│   │   ├── EnhancedMainActivity.kt   # Main screen with edit features
│   │   ├── AffirmationListActivity.kt  # Full affirmation management
│   │   └── PauseModeDialog.kt          # Pause options
│   ├── model/
│   │   └── AffirmationModel.java       # Data model for affirmations
│   ├── storage/
│   │   └── AffirmationStorage.kt       # Dynamic storage management
│   ├── EnhancedAffirmationManager.kt   # Core logic with all affirmations
│   ├── activity_main_enhanced.xml      # Enhanced UI layout
│   ├── activity_affirmation_list.xml   # Affirmation editor UI
│   └── item_affirmation.xml            # List item layout
├── build.gradle.kts       # Android build config
├── .github/
│   └── workflows/
│       └── build-apk.yml # Automatic build workflow
└── releases/              # Pre-built APKs
```

## 🔧 Technical Highlights

### 1. Dynamic Affirmation Storage
```kotlin
// Add affirmations programmatically
storage.addAffirmation(AffirmationModel("Your new affirmation"))

// Import from text (one per line)
storage.importFromPlainText("Affirmation 1\nAffirmation 2\n...")

// Export for sharing/backups
val exported = storage.exportAffirmationsPlainText()
```

### 2. Smart Shuffling Algorithm
```kotlin
// Picks from unused affirmations within current hour
val unused = allAffirmations.filter { it !in usedInHour }
val selected = unused.randomOrNull() ?: default
```

### 3. Universal Compatibility
```kotlin
// Works on all Android 7.0+ devices
if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
    startForegroundService(serviceIntent)
} else {
    startService(serviceIntent)
}
```

## 🚀 Quick Setup

### Build Yourself (Recommended)
1. Clone the repo: `git clone https://github.com/YOUR_USERNAME/nothing-phone-affirmations.git`
2. Open in Android Studio
3. Build → Build Bundle/APK → Build APK(s)
4. Transfer APK to phone → Install

### Pre-built APK
1. Go to **Releases** page
2. Download `affirmations-v1.0-enhanced.apk`
3. Enable "Install unknown apps" in Settings
4. Open file manager → Install APK

## 💼 Interview Showcase

This project demonstrates:

| Skill | How It's Used |
|-------|--------------|
| **Kotlin** | 95% Kotlin, clean modern syntax |
| **Android SDK** | Foreground services, notifications, preferences |
| **MVVM Pattern** | Separated UI, logic, and data layers |
| **Material Design** | Adaptive layouts, theming, animations |
| **Data Persistence** | SharedPreferences + JSON serialization |
| **Background Tasks** | Foreground service for reliable reminders |
| **Universal Compatibility** | API 24+ support with version checks |

## 🎯 Usage

1. Open app → Tap "Start"
2. Grant notification permission
3. Receive affirmation every 30 minutes
4. Tap "✏️ Add/Edit" to manage affirmations
5. Use "⏸️ Pause" for breaks

## 📦 Import/Export Example

### Export your affirmations:
```
Open app → ✏️ Add/Edit → Export
→ Share via email, cloud, or messaging
```

### Import new affirmations:
```
1. Copy your affirmations (one per line)
2. Open app → ✏️ Add/Edit → Import
3. Paste → Tap "Import"
4. Done! New affirmations are active
```

## 📱 Nothing Phone (1) Features

- ✅ Green theme matches phone aesthetics
- ✅ Optimized for phone-specific gestures
- ✅ Lightweight (under 5MB APK)
- ✅ No bloatware or unnecessary permissions

## ⚙️ Configuration

### Change reminder interval:
Edit `EnhancedAffirmationManager.kt`:
```kotlin
// Current: 30 minutes
private const val REMINDER_INTERVAL = 30 * 60 * 1000L
```

### Add more affirmations:
Simply add to the `DEFAULT_AFFIRMATIONS` list in `EnhancedAffirmationManager.kt`

## 🤝 Contributing

Perfect for interview demos! Shows:
- Clean code architecture
- User-friendly UI
- Professional documentation
- Universal device support
- Full feature lifecycle (add/edit/delete/import/export)

## 🔗 Links

- **GitHub Repo**: https://github.com/YOUR_USERNAME/nothing-phone-affirmations
- **Issues**: Report bugs or request features
- **Wiki**: More development tips

## 📜 License

MIT License - Feel free to fork and modify!