# PhiKotSim

**Kotlin-based Phigros Chart Simulator**

A comprehensive rhythm game simulator for Phigros charts with multi-format support, renderer-agnostic design, and customizable resource packs.

## 📊 Status

**Version:** 0.4.0 (Alpha)
**Completion:** 40% (4/10 critical modules)
**Last Updated:** 2025-11-02

## ✨ Features

### ✅ Implemented

- **Complete Chart System**
  - Beat and time representation
  - BPM management with multiple modes
  - Comprehensive event system (29 easing functions + bezier)
  - Parent-child judge line relationships
  - Binary and JSON serialization

- **Multi-Format Parsers**
  - RPE (Re: PhiEdit) with full support
  - PGR v1/v3 (Phigros Official)
  - Automatic format detection
  - Coordinate system conversion

- **Resource Pack System**
  - ZIP-based distribution
  - YAML configuration
  - Texture atlas slicing
  - Hold note segmentation
  - Image processing utilities

- **Animation System**
  - Sprite-based hit effects
  - Particle burst physics
  - Renderer-agnostic design
  - Color tinting support

### ⏳ Pending

- Judgment engine (hit detection, scoring)
- Audio synchronization and playback
- Rendering backends (JavaFX, LWJGL)
- Input handling (keyboard, touch)
- UI system (menus, overlays)
- Game loop and runtime

## 🏗️ Architecture

```
Application Layer (Main.kt)
        ├─ UI Layer (overlays, menus)
        ├─ Runtime Layer (input, scene, loop)
        └─ Core Systems
            ├─ Chart (data model, events)
            ├─ Resource (packs, animation)
            ├─ Judge (hit detection)
            ├─ Timing (audio sync)
            └─ Render (API, backends)
```

**Design Principles:**
- ✅ Modular with clear separation
- ✅ Format-agnostic internal representation
- ✅ Renderer-agnostic core
- ✅ No circular dependencies
- ✅ Extensive documentation (128 KB)

## 📚 Documentation

| Document | Description | Size |
|----------|-------------|------|
| [SUMMARY.txt](SUMMARY.txt) | Quick overview | 8 KB |
| [ARCHITECTURE.md](ARCHITECTURE.md) | Complete architecture | 25 KB |
| [MODULE_DEPENDENCIES.md](MODULE_DEPENDENCIES.md) | Dependency graph | 18 KB |
| [PROJECT_STATUS.md](PROJECT_STATUS.md) | Current status | 15 KB |
| [core/resource/README.md](src/core/resource/README.md) | Resource pack guide | 44 KB |
| [core/resource/animation/README.md](src/core/resource/animation/README.md) | Animation guide | 12 KB |
| [io/parser/README.md](src/io/parser/README.md) | Parser usage | 8 KB |
| [io/parser/FORMAT_COMPARISON.md](src/io/parser/FORMAT_COMPARISON.md) | Format comparison | 6 KB |

## 🚀 Quick Start

### Prerequisites

```kotlin
// build.gradle.kts
dependencies {
    implementation("org.json:json:20230227")
    implementation("org.yaml:snakeyaml:2.0")
}
```

### Load a Chart

```kotlin
import io.parser.RpeChartParser
import java.io.File

// Parse RPE chart
val parser = RpeChartParser()
val jsonString = File("chart.rpe.json").readText()
val chart = parser.parse(jsonString)

println("Chart: ${chart.meta.name}")
println("Lines: ${chart.judgeLines.size}")
println("Format: ${chart.chartFormat}")
```

### Load a Resource Pack

```kotlin
import core.resource.ResourcePackLoader

// Load resource pack
val loader = ResourcePackLoader()
val pack = loader.load("pack.zip")

println("Pack: ${pack.meta.name} v${pack.meta.version}")
println("Author: ${pack.meta.author}")

// Get textures
val tapTexture = pack.getTexture(NoteTexture.TAP)
val hitFxConfig = pack.hitEffectConfig
```

### Create Hit Effects

```kotlin
import core.resource.animation.*

// Setup manager
val manager = HitEffectManagerV2(
    width = 1920,
    height = 1080,
    config = pack.hitEffectConfig
)

// Spawn effect on perfect hit
manager.addEffect(
    x = noteX,
    y = noteY,
    kind = "Perfect",
    angleDeg = judgeLineRotation,
    startMs = currentTimeMs
)

manager.addBurst(
    x = noteX,
    y = noteY,
    kind = "Perfect",
    count = 6,
    startMs = currentTimeMs
)
```

## 📦 Module Overview

| Module | Status | Description |
|--------|--------|-------------|
| `core.chart` | ✅ Complete | Chart data model and events |
| `io.parser` | ✅ Complete | RPE and PGR parsers |
| `core.resource` | ✅ Complete | Resource pack system |
| `core.resource.animation` | ✅ Complete | Hit effect animations |
| `core.judge` | ⏳ Stub | Judgment engine |
| `core.timing` | ⏳ Stub | Timing manager |
| `render.*` | ⏳ Not started | Rendering backends |
| `runtime.*` | ⏳ Not started | Game loop and input |
| `ui` | ⏳ Stub | User interface |

## 🎯 Roadmap

### Milestone 1: Playable Prototype
- [ ] Implement render.api (rendering abstraction)
- [ ] Implement render.javafx (JavaFX backend)
- [ ] Implement core.timing (audio sync)
- [ ] Implement core.judge (hit detection)
- [ ] Implement runtime.input (keyboard/mouse)
- [ ] Implement runtime.scene (game loop)
- [ ] Create default resource pack
- [ ] Test with sample charts

### Milestone 2: Feature Complete
- [ ] Implement render.lwjgl (OpenGL backend)
- [ ] Implement UI system (menus, screens)
- [ ] Add audio playback
- [ ] Add replay system
- [ ] Performance optimization
- [ ] Chart editor integration

## 🔧 Key Technical Decisions

### Multi-Format Support
Unified internal representation supports multiple formats:
- **RPE**: 1=Tap, 2=Hold, 3=Flick, 4=Drag
- **PGR**: 1=Tap, 2=Drag, 3=Hold, 4=Flick

Both map correctly to internal `NoteType` enum.

### BPM Modes
Three BPM calculation strategies:
- **Global** (RPE): BPMList + per-line factor
- **Single** (PGR): Constant BPM per line
- **Hybrid**: Mixed mode

### Coordinate Systems
Universal conversion between:
- **RPE**: Center origin (-675~675, -450~450)
- **PGR v1**: Bottom-left (0~880, 0~520) with encoding
- **PGR v3**: Bottom-left (0~1, 0~1) normalized

All converted to normalized (0-1) internally.

### Renderer-Agnostic Design
Core logic has zero rendering code:
- `HitEffectRenderer` interface for backends
- `HitEffectManagerV2` calculates state only
- Image operations in separate utilities
- Time provided by caller (no internal clock)

## 🎨 Event System

### Normal Events (5 types)
- **MoveX, MoveY**: Judge line position
- **Alpha**: Opacity (0-255)
- **Rotate**: Rotation angle (degrees)
- **NoteSpeed**: Note movement speed

### Extended Events (4 types)
- **Color**: RGB tinting
- **ScaleX, ScaleY**: Scaling
- **Text**: Dynamic text with placeholders

### Easing Functions (29 types)
Linear, Sine, Quad, Cubic, Quart, Quint, Expo, Circ, Back, Elastic (in/out/in-out variants)

### Bezier Curves
Cubic bezier with Newton-Raphson solver and bisection fallback.

## 🎮 Supported Formats

| Format | Version | Status | Features |
|--------|---------|--------|----------|
| RPE | All | ✅ Complete | Full support including extended events |
| PGR | v1 | ✅ Complete | Encoded coordinates (1000*x+y) |
| PGR | v3 | ✅ Complete | Normalized coordinates (0-1) |
| PEC | - | ⏳ Stub | Planned |

## 📝 Note Type Mappings

**Internal (NoteType enum):**
```kotlin
enum class NoteType(val value: Int) {
    TAP(1),    // Click at judgment time
    HOLD(2),   // Click and hold
    FLICK(3),  // Swipe without clicking
    DRAG(4)    // Hold without clicking
}
```

**Format Mappings:**

| Type | Internal | RPE | PGR |
|------|----------|-----|-----|
| Tap | 1 | 1 | 1 |
| Drag | 4 | 4 | 2 |
| Hold | 2 | 2 | 3 |
| Flick | 3 | 3 | 4 |

## 🛠️ Development

### Build
```bash
./gradlew build
```

### Test
```bash
./gradlew test
```

### Run
```bash
./gradlew run
```

## 📄 License

TBD

## 🤝 Contributing

Current development is focused on core systems. Contribution guidelines will be added once the playable prototype is complete.

## 📞 Contact

TBD

---

**Powered by Kotlin** | **Built with ❤️**
