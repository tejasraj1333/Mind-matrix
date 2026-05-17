# 🚌 Yatri-Mitra — Shared Mobility Tracker

## Complete Implementation Roadmap

> **A step-by-step guide to building a real-time shared mobility simulation MVP with Android, Kotlin & Jetpack Compose.**

| Detail | Value |
|---|---|
| **Platform** | Android (API 24+) |
| **Language** | Kotlin |
| **UI Toolkit** | Jetpack Compose + Material 3 |
| **Architecture** | MVVM + StateFlow |
| **IDE** | Android Studio Hedgehog+ |

---

# Phase 1 — Project Setup

## Task 1.1 · Create the Android Studio Project

**Goal:** Scaffold an Empty Compose Activity project.

| Step | Action |
|---|---|
| 1 | File → New Project → **Empty Activity** (Compose) |
| 2 | Name: `YatriMitra` |
| 3 | Package: `com.yatrimitra.app` |
| 4 | Min SDK: **API 24** |
| 5 | Build language: **Kotlin DSL** |

**Files created:** `MainActivity.kt`, `build.gradle.kts` (app & project), `settings.gradle.kts`

- [ ] Project builds and runs on emulator with default "Hello Android" screen

---

## Task 1.2 · Configure Gradle Dependencies

**Goal:** Add all libraries needed for the MVP.

**File:** `app/build.gradle.kts`

```kotlin
dependencies {
    // Compose BOM
    val composeBom = platform("androidx.compose:compose-bom:2024.02.00")
    implementation(composeBom)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.ui:ui-tooling-preview")
    debugImplementation("androidx.compose.ui:ui-tooling")

    // Lifecycle + ViewModel
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.7.0")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.7.0")

    // Navigation
    implementation("androidx.navigation:navigation-compose:2.7.7")

    // Coroutines
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.7.3")

    // Splash API
    implementation("androidx.core:core-splashscreen:1.0.1")
}
```

Enable Compose in the `android` block:

```kotlin
android {
    buildFeatures { compose = true }
    composeOptions { kotlinCompilerExtensionVersion = "1.5.8" }
}
```

- [ ] Gradle syncs successfully with zero errors

---

## Task 1.3 · Setup Package Structure

**Goal:** Organize code by feature using a clean MVVM layout.

```
com.yatrimitra.app/
├── data/
│   └── model/          # Data classes
├── simulation/         # Simulation engine
├── ui/
│   ├── components/     # Reusable Compose components
│   ├── screens/        # Screen composables
│   └── theme/          # Material 3 theme
├── viewmodel/          # ViewModels
└── MainActivity.kt
```

- [ ] All packages created and visible in Android Studio

---

## Task 1.4 · Setup Material 3 Theme

**Goal:** Define a custom color palette, typography, and shapes.

**Files:** `ui/theme/Color.kt`, `Type.kt`, `Theme.kt`

```kotlin
// Color.kt
val YatriGreen = Color(0xFF2E7D32)
val YatriTeal  = Color(0xFF00897B)
val SurfaceDark = Color(0xFF121212)

// Theme.kt
@Composable
fun YatriMitraTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = YatriGreen,
            secondary = YatriTeal,
            surface = SurfaceDark
        ),
        typography = Typography,
        content = content
    )
}
```

- [ ] App runs with custom dark theme applied

---

# Phase 2 — Architecture Setup

## Task 2.1 · Create Model Classes

**Goal:** Define data structures for routes, stops, and vehicles.

**File:** `data/model/Models.kt`

```kotlin
data class Stop(val id: Int, val name: String, val x: Float, val y: Float)

data class Route(
    val id: Int,
    val name: String,
    val stops: List<Stop>,
    val color: Color
)

data class Vehicle(
    val id: Int,
    val routeId: Int,
    var currentX: Float,
    var currentY: Float,
    var speed: Float,          // km/h
    var currentStopIndex: Int,
    var distanceCovered: Float // km
)
```

- [ ] Model classes compile without errors

---

## Task 2.2 · Create Simulation State

**Goal:** Define a single immutable UI state class.

**File:** `data/model/SimulationState.kt`

```kotlin
data class SimulationState(
    val vehicles: List<Vehicle> = emptyList(),
    val routes: List<Route> = emptyList(),
    val isRunning: Boolean = false,
    val elapsedTimeMs: Long = 0L,
    val selectedVehicleId: Int? = null,
    val etaMinutes: Float = 0f
)
```

- [ ] State class created and importable across packages

---

## Task 2.3 · Create ViewModel

**Goal:** Build the central ViewModel using `StateFlow`.

**File:** `viewmodel/SimulationViewModel.kt`

```kotlin
class SimulationViewModel : ViewModel() {

    private val _state = MutableStateFlow(SimulationState())
    val state: StateFlow<SimulationState> = _state.asStateFlow()

    fun startSimulation() { /* Phase 4 */ }
    fun pauseSimulation() { /* Phase 4 */ }
    fun selectVehicle(id: Int) {
        _state.update { it.copy(selectedVehicleId = id) }
    }
}
```

- [ ] ViewModel instantiates in `MainActivity` without crash

---

## Task 2.4 · Connect StateFlow to UI

**Goal:** Observe state reactively in Compose.

**File:** `MainActivity.kt`

```kotlin
@Composable
fun AppRoot(vm: SimulationViewModel = viewModel()) {
    val state by vm.state.collectAsStateWithLifecycle()
    YatriMitraTheme {
        // Pass state to screens
        HomeScreen(state, onStart = { vm.startSimulation() })
    }
}
```

- [ ] UI recomposes when state changes (test with a dummy toggle)

---

# Phase 3 — UI Development

## Task 3.1 · Splash Screen

**Objective:** Show a branded splash using the AndroidX Splash API.

**File:** `MainActivity.kt`, `res/values/themes.xml`

```xml
<!-- themes.xml -->
<style name="Theme.YatriMitra.Splash" parent="Theme.SplashScreen">
    <item name="windowSplashScreenBackground">@color/yatri_green</item>
    <item name="windowSplashScreenAnimatedIcon">@drawable/ic_bus</item>
    <item name="postSplashScreenTheme">@style/Theme.YatriMitra</item>
</style>
```

```kotlin
// MainActivity.kt → onCreate
installSplashScreen()
```

- [ ] Splash screen displays for ~1 second on cold start

---

## Task 3.2 · Home Screen

**Objective:** Dashboard with route list, start/pause button, and status bar.

**Components:** `Card`, `LazyColumn`, `FloatingActionButton`, `TopAppBar`

```kotlin
@Composable
fun HomeScreen(state: SimulationState, onStart: () -> Unit) {
    Scaffold(
        topBar = { TopAppBar(title = { Text("Yatri-Mitra") }) },
        floatingActionButton = {
            FloatingActionButton(onClick = onStart) {
                Icon(if (state.isRunning) Icons.Default.Pause
                     else Icons.Default.PlayArrow, "Toggle")
            }
        }
    ) { padding ->
        LazyColumn(Modifier.padding(padding)) {
            items(state.routes) { route ->
                RouteCard(route)
            }
        }
    }
}
```

- [ ] Home screen renders route cards and FAB toggles icon

---

## Task 3.3 · Route Card Component

**Objective:** A tappable card showing route name, stop count, and color indicator.

```kotlin
@Composable
fun RouteCard(route: Route, onClick: () -> Unit = {}) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(8.dp).clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(16.dp)) {
            Box(Modifier.size(12.dp).background(route.color, CircleShape))
            Spacer(Modifier.width(12.dp))
            Column {
                Text(route.name, style = MaterialTheme.typography.titleMedium)
                Text("${route.stops.size} stops", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
```

- [ ] Cards display route info with colored dot indicator

---

## Task 3.4 · ETA Card Component

**Objective:** Floating card showing real-time ETA for selected vehicle.

```kotlin
@Composable
fun EtaCard(eta: Float, vehicleId: Int) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1B5E20))
    ) {
        Column(Modifier.padding(16.dp)) {
            Text("Vehicle #$vehicleId", style = MaterialTheme.typography.labelMedium, color = Color.White)
            Text("ETA: ${"%.1f".format(eta)} min",
                 style = MaterialTheme.typography.headlineMedium,
                 color = Color.White, fontWeight = FontWeight.Bold)
        }
    }
}
```

- [ ] ETA card shows and updates dynamically

---

## Task 3.5 · Route Canvas (Map View)

**Objective:** Draw routes, stops, and vehicles on a Compose `Canvas`.

```kotlin
@Composable
fun RouteMapCanvas(state: SimulationState) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        // Draw route lines
        state.routes.forEach { route ->
            val path = Path().apply {
                route.stops.forEachIndexed { i, stop ->
                    val px = stop.x * size.width
                    val py = stop.y * size.height
                    if (i == 0) moveTo(px, py) else lineTo(px, py)
                }
            }
            drawPath(path, color = route.color, style = Stroke(width = 4f))
        }
        // Draw stops as circles
        state.routes.flatMap { it.stops }.forEach { stop ->
            drawCircle(Color.White, radius = 8f,
                center = Offset(stop.x * size.width, stop.y * size.height))
        }
        // Draw vehicles as filled circles
        state.vehicles.forEach { v ->
            drawCircle(Color.Yellow, radius = 14f,
                center = Offset(v.currentX * size.width, v.currentY * size.height))
        }
    }
}
```

- [ ] Canvas draws routes as lines, stops as dots, vehicles as markers

---

## Task 3.6 · Stop Indicator Labels

**Objective:** Overlay stop names next to dots on the canvas.

Use `drawContext.canvas.nativeCanvas` with Android `Paint` to draw text on Canvas, or overlay a `Box` with positioned `Text` composables using `stop.x / stop.y` as fraction offsets.

- [ ] Stop names visible next to each dot on the map

---

## Task 3.7 · Vehicle Marker with Direction

**Objective:** Replace plain circle with a rotated arrow icon indicating heading.

Calculate heading angle between current position and next stop:

```kotlin
val angle = atan2(nextStop.y - vehicle.currentY, nextStop.x - vehicle.currentX)
```

Use `rotate(degrees = angle.toDegrees())` inside Canvas `drawPath` to render an arrow/triangle.

- [ ] Vehicles show directional indicators

---

# Phase 4 — Simulation Engine

## Task 4.1 · Define Route Data

**Goal:** Hardcode 2–3 sample routes with normalized (0..1) coordinates.

```kotlin
val sampleRoutes = listOf(
    Route(1, "Green Line", listOf(
        Stop(1, "Central Station", 0.1f, 0.5f),
        Stop(2, "Market Square",   0.3f, 0.3f),
        Stop(3, "University",      0.5f, 0.2f),
        Stop(4, "Tech Park",       0.7f, 0.4f),
        Stop(5, "Airport",         0.9f, 0.5f)
    ), Color.Green),
    Route(2, "Blue Line", listOf(
        Stop(6, "Harbor",     0.1f, 0.8f),
        Stop(7, "City Hall",  0.4f, 0.6f),
        Stop(8, "Stadium",    0.7f, 0.7f),
        Stop(9, "Mall",       0.9f, 0.8f)
    ), Color.Cyan)
)
```

- [ ] Routes render correctly on canvas

---

## Task 4.2 · Position Interpolation (Linear)

**Goal:** Smoothly move vehicles between stops.

**Math:**

```
Given two stops A(x₁,y₁) and B(x₂,y₂), and progress t ∈ [0,1]:
  x = x₁ + t × (x₂ - x₁)
  y = y₁ + t × (y₂ - y₁)
```

```kotlin
fun interpolate(a: Stop, b: Stop, t: Float): Pair<Float, Float> {
    return Pair(a.x + t * (b.x - a.x), a.y + t * (b.y - a.y))
}
```

- [ ] Vehicle glides smoothly between two stops when `t` is incremented

---

## Task 4.3 · Speed Generation

**Goal:** Simulate variable speed (15–60 km/h) with randomness.

```kotlin
fun generateSpeed(): Float {
    val base = 35f // avg km/h
    val variance = (-15..15).random()
    return (base + variance).coerceIn(15f, 60f)
}
```

Speed updates every ~2 seconds to simulate traffic.

- [ ] Speed varies realistically between updates

---

## Task 4.4 · Distance Tracking

**Goal:** Calculate cumulative distance from speed × time.

```
distance += speed(km/h) × (deltaTime(ms) / 3_600_000)
```

Each segment distance (between stops) is pre-calculated using Euclidean distance scaled to a configurable map size (e.g., 10 km total route length).

- [ ] `distanceCovered` increases proportionally to speed

---

## Task 4.5 · Coroutine-Based Game Loop

**Goal:** Run the simulation on a coroutine with a ~16 ms tick (60 FPS).

```kotlin
private var simulationJob: Job? = null

fun startSimulation() {
    simulationJob = viewModelScope.launch {
        _state.update { it.copy(isRunning = true) }
        while (isActive) {
            val dt = 16L
            updateVehicles(dt)
            _state.update { it.copy(elapsedTimeMs = it.elapsedTimeMs + dt) }
            delay(dt)
        }
    }
}

fun pauseSimulation() {
    simulationJob?.cancel()
    _state.update { it.copy(isRunning = false) }
}
```

- [ ] Vehicles move continuously; pause stops movement

---

## Task 4.6 · Segment Transition Logic

**Goal:** When a vehicle reaches `t = 1.0` on a segment, advance to the next stop.

```kotlin
fun updateVehicles(dt: Long) {
    _state.update { state ->
        state.copy(vehicles = state.vehicles.map { v ->
            val route = state.routes.first { it.id == v.routeId }
            val nextIndex = (v.currentStopIndex + 1) % route.stops.size
            val from = route.stops[v.currentStopIndex]
            val to = route.stops[nextIndex]
            val segDist = segmentDistance(from, to)
            val newDist = v.distanceCovered + v.speed * (dt / 3_600_000f)
            val progress = (newDist / segDist).coerceIn(0f, 1f)

            if (progress >= 1f) {
                v.copy(currentStopIndex = nextIndex, distanceCovered = 0f,
                    currentX = to.x, currentY = to.y, speed = generateSpeed())
            } else {
                val (nx, ny) = interpolate(from, to, progress)
                v.copy(currentX = nx, currentY = ny, distanceCovered = newDist)
            }
        })
    }
}
```

- [ ] Vehicles loop through all stops and wrap around

---

## Task 4.7 · Smooth Animation with `Animatable`

**Goal:** Use Compose `Animatable` for buttery-smooth marker movement.

Instead of raw position updates, animate between computed positions:

```kotlin
val animX = remember { Animatable(vehicle.currentX) }
val animY = remember { Animatable(vehicle.currentY) }

LaunchedEffect(vehicle.currentX, vehicle.currentY) {
    launch { animX.animateTo(vehicle.currentX, tween(16)) }
    launch { animY.animateTo(vehicle.currentY, tween(16)) }
}
```

- [ ] No visual stuttering; marker movement is fluid

---

# Phase 5 — ETA Logic

## Task 5.1 · ETA Formula

**Goal:** Calculate estimated time of arrival at a selected stop.

### Formula

```
ETA = Remaining Distance / Average Speed

Where:
  Remaining Distance = (segment_remaining) + Σ(future segment distances)
  Average Speed = rolling average of last N speed samples (or current speed)
```

### Example Calculation

| Value | Amount |
|---|---|
| Distance remaining | 3.2 km |
| Current speed | 28 km/h |
| **ETA** | **3.2 / 28 × 60 = 6.86 min** |

- [ ] ETA value is mathematically correct for test cases

---

## Task 5.2 · Dynamic Distance Calculation

```kotlin
fun remainingDistance(vehicle: Vehicle, targetStopIndex: Int, route: Route): Float {
    var dist = 0f
    var idx = vehicle.currentStopIndex
    // Current segment remaining
    val from = route.stops[idx]
    val to = route.stops[(idx + 1) % route.stops.size]
    dist += segmentDistance(from, to) - vehicle.distanceCovered
    idx = (idx + 1) % route.stops.size
    // Sum subsequent segments
    while (idx != targetStopIndex) {
        val next = (idx + 1) % route.stops.size
        dist += segmentDistance(route.stops[idx], route.stops[next])
        idx = next
    }
    return dist
}
```

- [ ] Distance decreases as vehicle approaches target

---

## Task 5.3 · Real-Time ETA Updates

Update ETA every 500 ms inside the simulation loop:

```kotlin
if (elapsedTimeMs % 500 < dt) {
    val selected = vehicles.find { it.id == state.selectedVehicleId }
    if (selected != null) {
        val dist = remainingDistance(selected, targetStop, route)
        val eta = if (selected.speed > 0) (dist / selected.speed) * 60f else 0f
        _state.update { it.copy(etaMinutes = eta) }
    }
}
```

- [ ] ETA countdown is smooth and reaches ~0 when vehicle arrives

---

# Phase 6 — State Persistence

## Task 6.1 · ViewModel Survives Rotation

**Goal:** Ensure `SimulationViewModel` is scoped to the Activity lifecycle.

Jetpack `viewModel()` already survives configuration changes. Verify by:

1. Start simulation → rotate device → confirm vehicles continue moving.

```kotlin
// Already handled — viewModel() uses ViewModelStore
val vm: SimulationViewModel = viewModel()
```

- [ ] Rotation does NOT restart or reset the simulation

---

## Task 6.2 · Preserve Timer State

**Goal:** `elapsedTimeMs` persists across rotation.

Since `StateFlow` lives in the ViewModel, elapsed time is automatically preserved. Add a visible timer to the UI:

```kotlin
Text("Elapsed: ${(state.elapsedTimeMs / 1000)}s")
```

- [ ] Timer continues counting after rotation

---

## Task 6.3 · Save State for Process Death (Optional)

**Goal:** Use `SavedStateHandle` for survival across process death.

```kotlin
class SimulationViewModel(private val savedState: SavedStateHandle) : ViewModel() {
    init {
        val savedElapsed = savedState.get<Long>("elapsed") ?: 0L
        _state.update { it.copy(elapsedTimeMs = savedElapsed) }
    }
    // Periodically save:
    fun saveState() {
        savedState["elapsed"] = _state.value.elapsedTimeMs
    }
}
```

- [ ] Simulation resumes after system kills and restores the app

---

# Phase 7 — Testing & Debugging

## Task 7.1 · Emulator Testing

| Test | How to Verify |
|---|---|
| Cold start | App shows splash → home screen |
| Route rendering | All routes and stops visible |
| Vehicle movement | Markers move along paths |
| Start/Pause | FAB toggles simulation |

- [ ] All basic flows work on Pixel 6 API 33 emulator

---

## Task 7.2 · Frame Rate & Lag Testing

Enable **GPU Profiling** in Developer Options → Profile GPU Rendering → On Screen as Bars.

| Symptom | Fix |
|---|---|
| Bars exceed 16 ms line | Reduce Canvas draw calls |
| Jank during list scroll | Use `key` in `LazyColumn` items |
| Recomposition storms | Add `@Stable` or `@Immutable` to state classes |

- [ ] No consistent frame drops below 30 FPS

---

## Task 7.3 · Rotation Testing

1. Start simulation with 3+ vehicles
2. Rotate 5 times rapidly
3. Verify: no crash, vehicles at same positions, timer continues

- [ ] Rotation stress test passes

---

## Task 7.4 · ETA Validation

Manually calculate expected ETA for known speed + distance. Compare with displayed value.

| Speed | Distance | Expected ETA | Tolerance |
|---|---|---|---|
| 30 km/h | 2 km | 4.0 min | ±0.5 min |
| 60 km/h | 5 km | 5.0 min | ±0.5 min |

- [ ] Displayed ETA within tolerance for all test cases

---

## Task 7.5 · Stress Testing

- Increase vehicles to 10+ per route
- Run for 5+ minutes
- Monitor memory in Android Profiler

| Metric | Acceptable |
|---|---|
| Memory growth | < 5 MB over 5 min |
| CPU usage | < 15% sustained |
| No ANR | ✓ |

- [ ] App stable under stress conditions

---

# Phase 8 — Documentation

## Task 8.1 · README.md

Create a `README.md` with these sections:

```markdown
# Yatri-Mitra 🚌
> Real-time shared mobility simulation for Android

## Features
- Real-time vehicle tracking on canvas map
- Dynamic ETA calculation
- Multi-route support
- Smooth 60 FPS animations

## Tech Stack
Kotlin · Jetpack Compose · Material 3 · MVVM · Coroutines

## Setup
1. Clone repo
2. Open in Android Studio
3. Run on emulator (API 24+)

## Architecture
MVVM with unidirectional data flow via StateFlow.
```

- [ ] README is complete and renders correctly on GitHub

---

## Task 8.2 · Code Comments

Add KDoc comments to all public classes and functions:

```kotlin
/**
 * Calculates remaining distance from [vehicle]'s current position
 * to [targetStopIndex] along the given [route].
 * @return distance in kilometers
 */
fun remainingDistance(vehicle: Vehicle, targetStopIndex: Int, route: Route): Float
```

- [ ] All public APIs have KDoc comments

---

## Task 8.3 · Architecture Diagram

```
┌──────────┐    StateFlow    ┌────────────┐    State    ┌───────────┐
│Simulation│ ──────────────► │  ViewModel  │ ─────────► │  Compose  │
│  Engine   │                │             │            │    UI     │
└──────────┘    User Events  └────────────┘  ◄───────  └───────────┘
```

- [ ] Architecture explanation added to README or separate doc

---

# Phase 9 — Final MVP Checklist

| # | Requirement | Status |
|---|---|---|
| 1 | Smooth vehicle animations (60 FPS) | ☐ |
| 2 | Real-time ETA updates (< 1s delay) | ☐ |
| 3 | No crashes on start/pause/rotate | ☐ |
| 4 | State persistence across rotation | ☐ |
| 5 | UI responsive on different screen sizes | ☐ |
| 6 | Clean MVVM architecture | ☐ |
| 7 | Multiple routes with distinct colors | ☐ |
| 8 | Stop labels visible on map | ☐ |
| 9 | Vehicle direction indicators | ☐ |
| 10 | README documentation complete | ☐ |
| 11 | Code comments on all public APIs | ☐ |
| 12 | Passes 5-minute stress test | ☐ |

---

# Phase 10 — Future Improvements & Scalability

## 🔮 Suggested Feature Enhancements

| Enhancement | Description |
|---|---|
| **Multi-modal transport** | Add auto-rickshaw, metro, bike layers |
| **User notifications** | Alert when vehicle is N minutes away |
| **Route search** | Search/filter routes by name or destination |
| **Dark/Light toggle** | Dynamic theme switching |
| **Accessibility** | TalkBack support, large text, high contrast |
| **Localization** | Hindi, Marathi, Tamil language support |

## 📈 Scalability Ideas

| Area | Approach |
|---|---|
| **100+ vehicles** | Switch Canvas to `LazyCanvas` or MapBox SDK |
| **City-scale routes** | Use real GeoJSON data with coordinate projection |
| **Multi-user** | WebSocket-based real-time sync |
| **Offline support** | Room database for route caching |

## ☁️ Backend Integration

| Component | Technology |
|---|---|
| **REST API** | Ktor / Spring Boot serving route & schedule data |
| **Real-time updates** | WebSocket or SSE for live vehicle positions |
| **Database** | PostgreSQL with PostGIS for spatial queries |
| **Auth** | Firebase Auth or JWT tokens |
| **Hosting** | AWS / GCP / Railway |

### Sample API Endpoint

```
GET /api/v1/routes/{routeId}/vehicles
Response: {
  "vehicles": [
    { "id": 1, "lat": 18.52, "lng": 73.85, "speed": 32.5, "heading": 45.0 }
  ]
}
```

## 📍 GPS Integration

| Step | Detail |
|---|---|
| 1 | Add `ACCESS_FINE_LOCATION` permission |
| 2 | Use `FusedLocationProviderClient` for user position |
| 3 | Show user's location on the Canvas |
| 4 | Calculate ETA from user's location to nearest stop |
| 5 | Auto-select nearest route based on proximity |

```kotlin
val locationClient = LocationServices.getFusedLocationProviderClient(context)
locationClient.lastLocation.addOnSuccessListener { location ->
    // Update user marker on canvas
}
```

## 🔥 Firebase Extensions

| Firebase Service | Use Case |
|---|---|
| **Firestore** | Store and sync route/vehicle data in real-time |
| **Cloud Functions** | Server-side ETA calculations, schedule generation |
| **Firebase Auth** | User login for saved routes and preferences |
| **Crashlytics** | Automatic crash reporting |
| **Remote Config** | Toggle features, update routes without app release |
| **Analytics** | Track route popularity, user engagement |

### Firestore Data Model

```
routes/
  {routeId}/
    name: "Green Line"
    stops: [{ name: "Central", lat: 18.52, lng: 73.85 }, ...]
    vehicles/
      {vehicleId}/
        lat: 18.53
        lng: 73.86
        speed: 28.5
        lastUpdated: Timestamp
```

---

> **🎓 This document is designed for hackathons, college projects, team collaboration, and GitHub documentation. Follow each phase sequentially, check off tasks as you complete them, and you will have a fully functional MVP by the end.**

---

*Built with ❤️ for the Yatri-Mitra project*
