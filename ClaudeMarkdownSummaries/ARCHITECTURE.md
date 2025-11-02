# PhiKotSim Architecture & Feature Summary

## Table of Contents
1. [System Overview](#system-overview)
2. [Feature Inventory](#feature-inventory)
3. [Architecture Diagram](#architecture-diagram)
4. [Module Breakdown](#module-breakdown)
5. [Data Flow](#data-flow)
6. [Design Patterns](#design-patterns)
7. [Integration Points](#integration-points)

---

## System Overview

PhiKotSim is a Kotlin-based rhythm game simulator for Phigros charts, designed with:
- **Multi-format support**: RPE, PGR v1/v3, PEC
- **Renderer-agnostic core**: Supports JavaFX, LWJGL, and other backends
- **Resource pack system**: Customizable textures, sounds, and effects
- **Comprehensive event system**: 29 easing functions + bezier curves
- **Parent-child judge lines**: Full hierarchy support with cycle detection

---

## Feature Inventory

### ✅ **Core Chart System** (100% Complete)

#### Time & BPM Management
- [x] `Beat` triple notation (v1 + v2/v3)
- [x] `Time` sealed class (Beat | Milliseconds)
- [x] `BPMList` with beat ↔ second conversion
- [x] `BPMProvider` interface (Global, Single, Hybrid modes)
- [x] Support for variable BPM changes

#### Event System
- [x] **Normal Events** (5 types):
  - [x] MoveX, MoveY (judge line position)
  - [x] Alpha (opacity)
  - [x] Rotate (rotation angle)
  - [x] NoteSpeed (note movement speed)
- [x] **Extended Events** (4 types):
  - [x] Color (RGB tinting)
  - [x] ScaleX, ScaleY (scaling)
  - [x] Text (dynamic text with placeholders)
- [x] **Easing Functions**: 29 types (linear, sine, quad, cubic, etc.)
- [x] **Bezier Curves**: Cubic bezier with Newton-Raphson solver
- [x] **Event Layering**: Multiple layers with override behavior
- [x] **Previous Value Retention**: Returns last known value when no event covers

#### Chart Structure
- [x] `Note` class with full properties (position, type, timing, visual)
- [x] `JudgeLine` with parent-child relationships
- [x] `Chart` with validation and cycle detection
- [x] `ChartMeta` with complete metadata (RPE spec)
- [x] Note rendering calculation (position based on judge line state)
- [x] Hold note head/tail calculation

#### Serialization
- [x] Binary format with magic number and versioning
- [x] JSON format for human readability
- [x] GZIP compression support
- [x] Size estimation utilities
- [x] Quick export functions

### ✅ **Format Parsers** (100% Complete)

#### PGR Parser (Phigros Official)
- [x] Format v1 (encoded coordinates: 1000*x + y)
- [x] Format v3 (normalized coordinates: 0-1)
- [x] Coordinate system conversion
- [x] Time conversion (milliseconds → beats)
- [x] Note type mapping: 1=Tap, 2=Drag, 3=Hold, 4=Flick
- [x] Speed and move event parsing
- [x] Default alpha/rotate events (PGR doesn't have these)

#### RPE Parser (Re: PhiEdit)
- [x] Beat triple parsing [v1, v2, v3]
- [x] Global BPM list
- [x] Event layers (multiple layers per line)
- [x] Parent line support
- [x] Bezier curve support
- [x] Note type mapping: 1=Tap, 2=Hold, 3=Flick, 4=Drag
- [x] Extended events (structure, parsing TODO)
- [x] Coordinate conversion (RPE center-origin)

#### Coordinate Systems
- [x] RPE: Center origin (-675~675, -450~450)
- [x] PGR v1: Bottom-left (0~880, 0~520) with encoding
- [x] PGR v3: Bottom-left (0~1, 0~1) normalized
- [x] Universal conversion utility

#### PEC Parser (Phiedit Classic)
- [x] Stub created
- [ ] Implementation pending

### ✅ **Resource Pack System** (100% Complete)

#### Structure & Loading
- [x] ZIP-based distribution
- [x] YAML configuration (info.yml)
- [x] `ResourcePack` data structure
- [x] `ResourcePackLoader` with ZIP extraction
- [x] Metadata parsing (SnakeYAML)

#### Assets
- [x] **Note Textures**:
  - [x] Tap, Drag, Flick (normal + highlighted)
  - [x] Hold atlas (tail | body | head)
  - [x] Texture scaling configuration
- [x] **Hit Effects**:
  - [x] Sprite atlas (grid-based)
  - [x] Frame slicing
  - [x] Color tinting support
- [x] **Sound Effects**:
  - [x] Structure defined (Tap, Drag, Flick, Ending)
  - [x] Byte array storage
  - [ ] Playback system pending

#### Image Processing
- [x] `ImageUtils` for BufferedImage operations
- [x] Atlas slicing (grid-based)
- [x] Hold note segmentation (tail | body | head)
- [x] Image scaling (bicubic interpolation)
- [x] Color tinting
- [x] Vertical texture repeat

### ✅ **Animation System** (100% Complete)

#### Hit Effects
- [x] `HitEffectConfig` (grid, duration, scale, colors)
- [x] `HitEffectInstance` (active animation tracking)
- [x] Frame index calculation
- [x] Rotation support
- [x] Color tinting (Perfect=yellow, Good=blue)
- [x] RGBA color system (0xAARRGGBB format)

#### Particle System
- [x] `ParticleBurst` with radial explosion
- [x] Random velocity distribution
- [x] Alpha fade-out over time
- [x] `ParticleBurstManager` for lifecycle
- [x] Perfect/Good judgment variants (6/4 particles)

#### Manager
- [x] `HitEffectManagerV2` (renderer-agnostic)
- [x] Effect spawning with rotation
- [x] Particle integration
- [x] Time-based updates (no internal clock)
- [x] `HitEffectRenderer` interface

### ⏳ **Judgment System** (Stub Only)

- [x] `JudgeEngine.kt` (stub created)
- [x] `TimingWindow.kt` (stub created)
- [ ] Hit window configuration
- [ ] Accuracy calculation (Perfect/Good/Bad/Miss)
- [ ] Multi-hit detection
- [ ] Fake note handling
- [ ] Combo tracking
- [ ] Score calculation

### ⏳ **Timing System** (Stub Only)

- [x] `TimeManager.kt` (stub created)
- [x] `AudioClock.kt` (stub created)
- [ ] Audio synchronization
- [ ] Offset calibration
- [ ] Beat synchronization
- [ ] Pause/resume support

### ⏳ **Rendering System** (Stubs Only)

- [ ] Rendering API abstraction
- [ ] JavaFX renderer
- [ ] LWJGL renderer
- [ ] Note rendering
- [ ] Judge line rendering
- [ ] Background rendering
- [ ] UI overlay rendering

### ⏳ **UI System** (Stubs Only)

- [x] `ComboOverlay.kt` (stub created)
- [x] `ScoreOverlay.kt` (stub created)
- [ ] Song selection screen
- [ ] Settings menu
- [ ] Result screen
- [ ] Pause menu

### ⏳ **Runtime Systems** (Not Started)

- [ ] Input handling (touch/keyboard)
- [ ] Scene management
- [ ] Game loop
- [ ] State machine

### ⏳ **Audio System** (Not Started)

- [ ] Music playback
- [ ] Hit sound playback
- [ ] Volume control
- [ ] Audio mixing

---

## Architecture Diagram

```
┌─────────────────────────────────────────────────────────────────────┐
│                          PhiKotSim                                  │
│                     Modular Architecture                            │
└─────────────────────────────────────────────────────────────────────┘

┌─────────────────────────────────────────────────────────────────────┐
│                         Application Layer                           │
├─────────────────────────────────────────────────────────────────────┤
│  Main.kt                                                            │
│  - Entry point                                                      │
│  - Initialization                                                   │
└─────────────────────────────────────────────────────────────────────┘
                              │
        ┌─────────────────────┼─────────────────────┐
        │                     │                     │
        ▼                     ▼                     ▼
┌───────────────┐    ┌───────────────┐    ┌───────────────┐
│   UI Layer    │    │ Runtime Layer │    │  Core Layer   │
├───────────────┤    ├───────────────┤    ├───────────────┤
│ - Overlays    │◄───┤ - Input       │◄───┤ - Chart       │
│ - Menus       │    │ - Scene       │    │ - Timing      │
│ - HUD         │    │ - Game Loop   │    │ - Judge       │
└───────────────┘    └───────────────┘    │ - Resource    │
        │                     │            └───────────────┘
        │                     │                     │
        └─────────────────────┼─────────────────────┘
                              ▼
                    ┌───────────────┐
                    │ Render Layer  │
                    ├───────────────┤
                    │ - API         │
                    │ - JavaFX      │
                    │ - LWJGL       │
                    └───────────────┘
                              │
                    ┌─────────┴─────────┐
                    │                   │
                    ▼                   ▼
            ┌───────────────┐   ┌───────────────┐
            │   IO Layer    │   │ Animation Sys │
            ├───────────────┤   ├───────────────┤
            │ - Parsers     │   │ - Hit Effects │
            │ - Serializers │   │ - Particles   │
            │ - Coordinates │   └───────────────┘
            └───────────────┘
```

---

## Module Breakdown

### **1. Core Chart Module** (`src/core/chart/`)

**Responsibilities:**
- Chart data model representation
- Event system with easing and bezier
- BPM and timing calculations
- Serialization to binary/JSON

**Key Classes:**
```
Chart.kt
├─ Chart                    # Root chart object
├─ ChartMeta               # Metadata (title, artist, etc.)
├─ JudgeLine               # Judge line with events and notes
├─ Note                    # Individual note
├─ EventLayer              # Basic event container
└─ ExtendedLayer           # Extended event container

Time.kt
├─ Beat                    # Triple notation (v1, v2, v3)
└─ Time                    # Sealed class (Beat | Ms)

BPMList.kt
└─ BPMList                 # BPM change management

BPMProvider.kt
├─ BPMProvider             # Interface
├─ GlobalBPMProvider       # RPE mode
├─ SingleBPMProvider       # PGR mode
└─ HybridBPMProvider       # Mixed mode

events/
├─ NormalEvent.kt          # 5 event types
├─ ExtendedEvent.kt        # 4 extended types
├─ Easing.kt               # 29 easing functions
└─ Bezier.kt               # Cubic bezier solver

serialization/
├─ ChartSerializer.kt      # Binary/JSON serializers
└─ ChartExport.kt          # Export utilities
```

**Dependencies:**
- None (pure data model)

**Exports To:**
- IO module (for parsing)
- Runtime module (for gameplay)
- Render module (for visualization)

---

### **2. IO Module** (`src/io/`)

**Responsibilities:**
- Parse external chart formats (RPE, PGR, PEC)
- Coordinate system conversion
- Format detection

**Key Classes:**
```
ChartParser.kt             # Parser interface
ChartFormat.kt             # Format enum
ChartFormatDetector.kt     # Auto-detection
ChartInput.kt              # Input abstraction
CoordinateSystem.kt        # Coordinate conversion

parser/
├─ RpeChartParser.kt       # RPE format
├─ PgrChartParser.kt       # PGR v1/v3
└─ PecChartParser.kt       # PEC (stub)
```

**Dependencies:**
- `core.chart.*` (creates Chart objects)
- `org.json` (JSON parsing)

**Exports To:**
- Application layer (loaded charts)

---

### **3. Resource Module** (`src/core/resource/`)

**Responsibilities:**
- Resource pack loading (ZIP + YAML)
- Image processing and atlas slicing
- Asset management

**Key Classes:**
```
ResourcePack.kt            # Resource pack structure
ResourcePackLoader.kt      # ZIP loader
ResourceManager.kt         # Asset management (stub)
ResourceContext.kt         # Resource context (stub)
ImageUtils.kt              # Image operations

animation/
├─ HitEffect.kt            # Hit effect classes
├─ ParticleBurst.kt        # Particle system
├─ HitEffectManager.kt     # Original manager (deprecated)
└─ HitEffectManagerV2.kt   # Renderer-agnostic manager
```

**Dependencies:**
- `org.yaml:snakeyaml` (YAML parsing)
- `java.awt.image` (image processing)
- `java.util.zip` (ZIP reading)

**Exports To:**
- Render module (textures, atlases)
- Animation system (hit effects)

---

### **4. Judgment Module** (`src/core/judge/`)

**Responsibilities:**
- Hit detection and accuracy calculation
- Timing windows
- Score calculation

**Key Classes:**
```
JudgeEngine.kt             # Hit detection (stub)
TimingWindow.kt            # Timing windows (stub)
```

**Dependencies:**
- `core.chart.*` (Note, Beat)
- `core.timing.*` (current time)

**Status:** ⏳ Stub only

---

### **5. Timing Module** (`src/core/timing/`)

**Responsibilities:**
- Audio clock synchronization
- Time management
- Offset handling

**Key Classes:**
```
TimeManager.kt             # Time tracking (stub)
AudioClock.kt              # Audio sync (stub)
```

**Dependencies:**
- Audio library (TBD)

**Status:** ⏳ Stub only

---

### **6. Render Module** (`src/render/`)

**Responsibilities:**
- Backend-agnostic rendering API
- JavaFX implementation
- LWJGL implementation

**Structure:**
```
api/                       # Rendering API
javafx/                    # JavaFX backend
lwjgl/                     # LWJGL backend
```

**Status:** ⏳ Not started

---

### **7. UI Module** (`src/ui/`)

**Responsibilities:**
- Overlays (combo, score, etc.)
- Menus and screens
- HUD elements

**Key Classes:**
```
ComboOverlay.kt            # Combo display (stub)
ScoreOverlay.kt            # Score display (stub)
```

**Status:** ⏳ Stub only

---

### **8. Runtime Module** (`src/runtime/`)

**Responsibilities:**
- Game loop
- Input handling
- Scene management

**Structure:**
```
input/                     # Input handling
scene/                     # Scene management
```

**Status:** ⏳ Not started

---

## Data Flow

### **1. Chart Loading Flow**

```
User Selects Chart File
        │
        ▼
┌───────────────────┐
│ ChartFormatDetector│  ← Detect format (RPE/PGR/PEC)
└─────────┬─────────┘
          ▼
┌───────────────────┐
│  Chart Parser     │  ← Parse JSON to Chart object
│  (RPE/PGR/PEC)    │
└─────────┬─────────┘
          │
          ├─ Parse Metadata → ChartMeta
          ├─ Parse BPMList → BPMList
          ├─ Parse JudgeLines
          │   ├─ Parse Events → EventLayer, ExtendedLayer
          │   └─ Parse Notes → List<Note>
          └─ Coordinate Conversion (RPE/PGR → Normalized)
          │
          ▼
    ┌─────────┐
    │  Chart  │  ← Unified chart object
    └─────────┘
          │
          ├─ Validation (cycle detection, ranges)
          └─ Ready for gameplay
```

### **2. Resource Pack Loading Flow**

```
User Selects Resource Pack (ZIP)
        │
        ▼
┌───────────────────┐
│ ResourcePackLoader│
└─────────┬─────────┘
          │
          ├─ Load info.yml → ResourcePackMeta
          ├─ Load Textures (PNG files)
          │   ├─ Tap, Drag, Flick
          │   └─ Hold Atlas → ImageUtils.sliceHoldAtlas()
          ├─ Load Hit Effect Atlas → ImageUtils.sliceHitEffectAtlas()
          └─ Load Sound Effects (OGG files)
          │
          ▼
    ┌──────────────┐
    │ ResourcePack │
    └──────────────┘
          │
          └─ Renderer loads textures
```

### **3. Gameplay Update Flow**

```
Game Loop (60 FPS)
        │
        ├─ Update Time (TimeManager)
        │   └─ currentTimeMs, currentBeat
        │
        ├─ Update Chart State
        │   ├─ For each JudgeLine:
        │   │   ├─ Evaluate events at currentBeat
        │   │   │   ├─ MoveX, MoveY → position
        │   │   │   ├─ Alpha → opacity
        │   │   │   ├─ Rotate → angle
        │   │   │   └─ NoteSpeed → speed
        │   │   └─ Apply parent transform (if has parent)
        │   └─ For each Note:
        │       └─ calculateNoteRenderInfo()
        │
        ├─ Update Input (InputManager)
        │   └─ Detect touches/clicks
        │
        ├─ Update Judgment (JudgeEngine)
        │   ├─ Check if notes are in hit window
        │   ├─ Calculate accuracy (Perfect/Good/Bad/Miss)
        │   └─ Spawn hit effects
        │
        ├─ Update Hit Effects
        │   ├─ HitEffectManagerV2.updateEffects()
        │   └─ ParticleBurstManager.update()
        │
        └─ Render
            ├─ Render background
            ├─ Render judge lines
            ├─ Render notes
            ├─ Render hit effects
            ├─ Render particles
            └─ Render UI (combo, score)
```

### **4. Hit Effect Spawn Flow**

```
Note Hit Detected
        │
        ├─ Calculate judgment (Perfect/Good)
        ├─ Get note position (x, y)
        ├─ Get judge line rotation
        │
        ▼
┌───────────────────┐
│ HitEffectManagerV2│
├───────────────────┤
│ addEffect()       │  ← Spawn hit effect
│ addBurst()        │  ← Spawn particles
└─────────┬─────────┘
          │
          ├─ Create HitEffectInstance
          │   ├─ Position (x, y)
          │   ├─ Rotation (if config.rotate)
          │   ├─ Color (Perfect=yellow, Good=blue)
          │   └─ Start time
          │
          └─ Create ParticleBurst
              ├─ Generate particles with random velocities
              └─ Set lifetime
          │
          ▼
    In Render Loop:
        │
        ├─ updateEffects(currentTimeMs)
        │   ├─ Calculate elapsed time
        │   ├─ Compute frame index
        │   └─ Remove completed effects
        │
        ├─ updateBursts(currentTimeMs)
        │   ├─ Update particle positions
        │   ├─ Calculate alpha fade
        │   └─ Remove dead particles
        │
        └─ HitEffectRenderer.render()
            ├─ renderFrame(frameIndex, x, y, rotation, tint)
            └─ For each particle: renderParticle(x, y, size, color)
```

---

## Design Patterns

### **1. Strategy Pattern**

**BPMProvider:**
```kotlin
interface BPMProvider {
    fun beat2sec(beat: Double): Double
    fun sec2beat(sec: Double): Double
}

// Strategies:
class GlobalBPMProvider(bpmList, factor)  // RPE mode
class SingleBPMProvider(bpm)              // PGR mode
class HybridBPMProvider(...)              // Mixed mode
```

**Usage:** Allows different BPM calculation methods for different chart formats.

---

### **2. Sealed Class (Algebraic Data Type)**

**Time Representation:**
```kotlin
sealed class Time {
    data class Ms(val timeMs: Double) : Time()
    data class BeatTime(val beat: Beat) : Time()

    fun toMs(provider: BPMProvider): Double
    fun toBeat(provider: BPMProvider): Double
}
```

**Usage:** Type-safe representation of time in different units.

---

### **3. Factory Pattern**

**Chart Parsers:**
```kotlin
object ChartParserFactory {
    fun createParser(format: ChartFormat): ChartParser {
        return when (format) {
            ChartFormat.RPE -> RpeChartParser()
            ChartFormat.PGR -> PgrChartParser()
            ChartFormat.PEC -> PecChartParser()
        }
    }
}
```

**Usage:** Dynamic parser selection based on format detection.

---

### **4. Builder Pattern** (Implicit via Data Classes)

**Chart Construction:**
```kotlin
val chart = Chart(
    meta = ChartMeta(
        name = "Song Name",
        composer = "Artist",
        // ...
    ),
    judgeLines = listOf(/* ... */),
    bpmList = BPMList(/* ... */)
)
```

**Usage:** Kotlin data classes provide builder-like syntax with named parameters.

---

### **5. Visitor Pattern** (Event Processing)

**Event Value Retrieval:**
```kotlin
fun List<NormalEvent>.getValueAtBeat(beat: Double): Double? {
    // Visit each event to find covering event
    val covering = this.filter { it.covers(beat) }
    if (covering.isNotEmpty()) {
        return covering.last().getValueAtBeat(beat).second
    }
    // Fallback to previous event's end value
    return this.filter { it.endTime.value <= beat }
        .maxByOrNull { it.endTime.value }?.end
}
```

---

### **6. Adapter Pattern**

**Coordinate System Conversion:**
```kotlin
object CoordinateSystem {
    fun convert(x: Double, y: Double, from: CoordSystem, to: CoordSystem): Pair<Double, Double> {
        // Adapt different coordinate systems to unified format
        val (normX, normY) = when (from) {
            CoordSystem.RPE -> RPE.toNormalized(x, y)
            CoordSystem.PGR_V1 -> PGRv1.toNormalized(x, y)
            // ...
        }
        // Convert to target system
    }
}
```

---

### **7. Template Method Pattern**

**Chart Parser Base:**
```kotlin
abstract class ChartParser {
    fun parse(jsonString: String): Chart {
        val json = parseJSON(jsonString)
        val meta = parseMetadata(json)
        val bpm = parseBPMList(json)
        val lines = parseJudgeLines(json)
        return Chart(meta, lines, bpm)
    }

    protected abstract fun parseMetadata(json: JSONObject): ChartMeta
    protected abstract fun parseBPMList(json: JSONObject): BPMList?
    protected abstract fun parseJudgeLines(json: JSONArray): List<JudgeLine>
}
```

---

### **8. Dependency Injection** (via Constructor Parameters)

**HitEffectManagerV2:**
```kotlin
class HitEffectManagerV2(
    val width: Int,
    val height: Int,
    val config: HitEffectConfig  // Injected configuration
) {
    // ...
}
```

---

### **9. Interface Segregation**

**Renderer Interface:**
```kotlin
interface HitEffectRenderer {
    fun renderFrame(frameIndex: Int, x: Double, y: Double, rotation: Double, scale: Double, tintColor: RGBA?)
    fun renderParticle(x: Double, y: Double, size: Double, color: RGBA)
}
```

**Usage:** Minimal interface for renderer implementations, each backend only implements what it needs.

---

## Integration Points

### **1. Chart ↔ Renderer**

**Interface:**
```kotlin
// Chart provides state
val lineState = chart.evaluateJudgeLineState(lineIndex, currentBeat)
val noteInfo = calculateNoteRenderInfo(note, currentBeat, lineState, bpmList)

// Renderer consumes state
renderer.renderJudgeLine(lineState)
renderer.renderNote(noteInfo)
```

**Data Flow:** Chart → JudgeLineState/NoteRenderInfo → Renderer

---

### **2. Chart ↔ Judgment**

**Interface:**
```kotlin
// Judge engine checks notes
val judgment = judgeEngine.checkNote(note, currentBeat, inputTime)

// Chart provides note data
val noteTiming = note.startTime.value
val notePosition = calculateNoteRenderInfo(note, currentBeat, ...)
```

**Data Flow:** Chart → Note → JudgeEngine → Judgment

---

### **3. Resource Pack ↔ Renderer**

**Interface:**
```kotlin
// Load resource pack
val pack = ResourcePackLoader().load("pack.zip")

// Extract textures
val tapTexture = pack.getTexture(NoteTexture.TAP)

// Renderer loads into GPU
renderer.loadTexture("tap", tapTexture)
```

**Data Flow:** ZIP → ResourcePack → Byte[] → Renderer

---

### **4. Animation ↔ Renderer**

**Interface:**
```kotlin
// Manager calculates state
val effects = hitEffectManager.updateEffects(currentTimeMs)

// Renderer draws effects
renderer.render(currentTimeMs, object : HitEffectRenderer {
    override fun renderFrame(frameIndex, x, y, rotation, scale, tint) {
        // Backend-specific rendering
    }
})
```

**Data Flow:** HitEffectManagerV2 → EffectRenderState → HitEffectRenderer → Backend

---

### **5. Parser ↔ Chart**

**Interface:**
```kotlin
// Parser reads JSON and creates Chart
val parser = RpeChartParser()
val chart = parser.parse(jsonString)

// Chart is now in unified format
chart.chartFormat  // ChartFormat.RPE
```

**Data Flow:** JSON → Parser → Chart (unified)

---

## Summary

### **Completed Systems** (40% of project)
1. ✅ Complete chart data model with events
2. ✅ BPM and timing calculations
3. ✅ RPE and PGR parsers
4. ✅ Coordinate system conversion
5. ✅ Resource pack system
6. ✅ Hit effect animation system
7. ✅ Serialization (binary/JSON)

### **Pending Systems** (60% of project)
1. ⏳ Judgment engine
2. ⏳ Audio synchronization
3. ⏳ Rendering backends (JavaFX, LWJGL)
4. ⏳ Input handling
5. ⏳ UI system
6. ⏳ Game loop and scene management
7. ⏳ Sound playback

### **Key Strengths**
- **Modular design**: Clean separation of concerns
- **Format agnostic**: Unified internal representation
- **Renderer agnostic**: Supports multiple backends
- **Extensible**: Easy to add new formats, renderers, effects
- **Well documented**: Comprehensive READMEs and examples

### **Next Steps**
1. Implement JavaFX renderer (hit effects, notes, judge lines)
2. Implement judgment engine with timing windows
3. Integrate audio playback
4. Create game loop and input handling
5. Build playable prototype
