# 🚌 Yatri-Mitra

> **Real-time shared mobility simulation for Android**

Yatri-Mitra is an Android MVP that simulates multi-route public transit vehicles moving along predefined routes, with smooth 60 FPS animations, dynamic ETA calculations, and a modern Material 3 dark-theme interface.

---

## ✨ Features

| Feature | Description |
|---|---|
| **Real-time vehicle tracking** | Vehicles move smoothly along route paths on a Canvas map |
| **Dynamic ETA calculation** | Select a destination stop and see live ETA updates |
| **Multi-route support** | 3 distinct routes (Green, Blue, Amber) with unique colors |
| **Smooth 60 FPS animations** | Spring-physics-based marker movement via Compose `Animatable` |
| **Directional indicators** | Arrow-shaped vehicle markers rotate toward travel direction |
| **Stop selection** | Tap filter chips to choose a destination for ETA tracking |
| **State persistence** | Survives rotation and process death via `SavedStateHandle` |
| **Start/Pause/Reset** | Full simulation lifecycle control |

---

## 🛠️ Tech Stack

| Technology | Purpose |
|---|---|
| **Kotlin** | Primary language |
| **Jetpack Compose** | Declarative UI framework |
| **Material 3** | Design system (dark theme) |
| **MVVM** | Architecture pattern |
| **StateFlow** | Reactive state management |
| **Coroutines** | Async simulation game loop |
| **SavedStateHandle** | Process death recovery |
| **AndroidX Splash** | Branded splash screen |
| **JUnit 4** | Unit testing |

---

## 📱 Setup

### Prerequisites

- **Android Studio Hedgehog** (2023.1.1) or later
- **JDK 8+**
- **Android SDK** with API 24+ (min) and API 34 (target)

### Build & Run

```bash
# Clone the repository
git clone <repository-url>
cd MM_84

# Build the debug APK
./gradlew assembleDebug

# Run unit tests
./gradlew testDebugUnitTest

# Install on connected device/emulator
./gradlew installDebug
```

> **Tip:** Open the project in Android Studio and click ▶ Run for the best development experience.

---

## 🏗️ Architecture

### MVVM with Unidirectional Data Flow

```
┌──────────────────┐         ┌──────────────────┐
│ SimulationConfig │────────►│ SimulationEngine  │
│  (tunable params) │         │  (pure math)      │
└──────────────────┘         └────────┬─────────┘
                                      │ advanceAll()
                             ┌────────▼─────────┐
                             │   ViewModel       │
                             │  (coroutine loop) │
                             └────────┬─────────┘
                                      │ StateFlow
                             ┌────────▼─────────┐
                             │   Compose UI      │
                             │  Home ↔ Map       │
                             └────────┬─────────┘
                                      │
                             ┌────────▼─────────┐
                             │ AnimatedVehicle   │
                             │ (spring physics)  │
                             └────────┬─────────┘
                                      │
                             ┌────────▼─────────┐
                             │   Canvas          │
                             │ routes+stops+vehicles │
                             └──────────────────┘
```

### Key Design Principles

1. **Pure simulation engine** — `SimulationEngine` has zero Android dependencies; all math is isolated and unit-testable.
2. **Single source of truth** — `SimulationState` data class emitted via `StateFlow`; Compose recomposes only on changes.
3. **Immutable state** — Every field is `val`; vehicles and routes are copied on update.
4. **Separation of concerns** — ViewModel owns the coroutine loop; engine does the math; UI renders state.

---

## 📁 Project Structure

```
com.yatrimitra.app/
├── data/
│   ├── model/
│   │   ├── Models.kt          # Stop, Route, Vehicle data classes
│   │   └── SimulationState.kt # Immutable UI state
│   └── SampleData.kt          # Hardcoded routes + utility functions
├── simulation/
│   ├── SimulationConfig.kt    # Tunable parameters
│   └── SimulationEngine.kt    # Pure math: movement, ETA, distance
├── ui/
│   ├── components/
│   │   ├── AnimatedVehicle.kt  # Compose Animatable for smooth motion
│   │   ├── EtaCard.kt          # ETA display with urgency colors
│   │   ├── RouteCard.kt        # Route info card for home screen
│   │   ├── RouteMapCanvas.kt   # Canvas: routes, stops, vehicles
│   │   ├── SimulationStatusBar.kt # Live metrics bar
│   │   └── StopSelector.kt     # Destination stop filter chips
│   ├── screens/
│   │   ├── HomeScreen.kt       # Dashboard with route list
│   │   └── MapScreen.kt        # Full-screen map view
│   ├── theme/
│   │   ├── Color.kt            # Brand palette
│   │   ├── Type.kt             # Typography
│   │   └── Theme.kt            # Material 3 dark/light scheme
│   └── Navigation.kt           # Sealed class navigation routes
├── viewmodel/
│   └── SimulationViewModel.kt  # StateFlow + SavedStateHandle
└── MainActivity.kt             # Entry point + NavHost
```

---

## 🔧 Configuration

Simulation behavior is tunable via `SimulationConfig`:

| Parameter | Default | Description |
|---|---|---|
| `tickMs` | 16 | Tick interval (~60 FPS) |
| `baseSpeedKmh` | 35 | Average vehicle speed |
| `minSpeedKmh` / `maxSpeedKmh` | 15 / 60 | Speed bounds |
| `speedVariance` | 15 | Max ± deviation from base |
| `timeMultiplier` | 5.0 | Simulation speed (5x = fast demo) |
| `routeScaleKm` | 10.6 | Normalized → real km conversion |
| `etaUpdateIntervalMs` | 500 | ETA recalculation frequency |

---

## 🧪 Testing

### Unit Tests

| Test Suite | Assertions | Covers |
|---|---|---|
| `DataValidationTest` | 35+ | Routes, stops, vehicles, interpolation, state |
| `SimulationEngineTest` | 20+ | Movement, speed, ETA, distance, wrap-around |
| `EtaValidationTest` | 15+ | Known ETA calculations, tolerance, countdown |

```bash
# Run all tests
./gradlew testDebugUnitTest
```

### Manual Testing Checklist

| Test | How to Verify |
|---|---|
| Cold start | App shows splash → home screen |
| Route rendering | All 3 routes visible with distinct colors |
| Vehicle movement | Markers move smoothly along paths |
| Start/Pause | FAB toggles simulation on/off |
| Stop selection | Tap chip → ETA updates for that destination |
| Rotation | Rotate device → timer continues, vehicles keep moving |
| Process death | Background app → kill → reopen → timer restored |

---

## 📄 License

This project is built for educational and hackathon purposes.

---

*Built with ❤️ for the Yatri-Mitra project*
