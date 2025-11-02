# UI Overlay System

Complete UI overlay system for PhiKotSim with gameplay HUD, menus, and debug tools.

## Features

### ✅ Implemented Overlays

1. **GameplayOverlay** - In-game HUD
   - Real-time score display
   - Combo counter with pulse animation
   - Accuracy percentage
   - Perfect/Good/Miss counts
   - Judgment text with fade animation ("Perfect", "Good", "Miss")
   - Max combo tracking

2. **PauseOverlay** - Pause menu
   - Semi-transparent background
   - Menu options (Resume, Restart, Quit)
   - Keyboard and mouse navigation
   - Fade-in animation

3. **ResultsOverlay** - End-game results screen
   - Final score with count-up animation
   - Grade display (φ, S, A, B, C, F)
   - Detailed statistics
   - Retry/Quit options

4. **DebugOverlay** - Performance monitoring
   - FPS counter with color coding
   - Frame time graph
   - Render statistics (draw calls, vertices, etc.)
   - Beat and time information
   - Memory usage
   - Toggle with F3 key

5. **OverlayManager** - Overlay orchestration
   - Layer-based rendering
   - Input routing (top to bottom)
   - Show/hide/toggle overlays
   - Lifecycle management

## Architecture

```
Overlay (interface)
  ├─ GameplayOverlay
  ├─ PauseOverlay
  ├─ ResultsOverlay
  └─ DebugOverlay

OverlayManager
  ├─ update(deltaMs)
  ├─ render(renderer, width, height)
  └─ handleInput(event)
```

## Quick Start

### 1. Setup Overlays

```kotlin
import ui.*
import core.judge.JudgeEngine
import core.chart.Chart
import core.timing.TimeManager
import render.api.RenderStats

// Create overlays
val gameplayOverlay = GameplayOverlay(judgeEngine)
val pauseOverlay = PauseOverlay(
    onResume = { resumeGame() },
    onRestart = { restartLevel() },
    onQuit = { returnToMenu() }
)
val resultsOverlay = ResultsOverlay(
    chart = chart,
    judgeEngine = judgeEngine,
    onRetry = { retryLevel() },
    onQuit = { returnToMenu() }
)
val debugOverlay = DebugOverlay(
    timeManager = timeManager,
    renderStats = renderStats
)

// Create manager
val overlayManager = OverlayManager()
overlayManager.addOverlay("gameplay", gameplayOverlay, OverlayLayer.GAMEPLAY)
overlayManager.addOverlay("pause", pauseOverlay, OverlayLayer.PAUSE)
overlayManager.addOverlay("results", resultsOverlay, OverlayLayer.RESULTS)
overlayManager.addOverlay("debug", debugOverlay, OverlayLayer.DEBUG)
```

### 2. Game Loop Integration

```kotlin
// In your main game loop
fun update(deltaMs: Double) {
    // Update game logic
    judgeEngine.update(currentTimeMs)

    // Update overlays
    overlayManager.update(deltaMs)
}

fun render() {
    renderer.beginFrame()

    // Render game scene
    renderChart()
    renderNotes()
    renderEffects()

    // Render overlays on top
    overlayManager.render(renderer, screenWidth, screenHeight)

    renderer.endFrame()
}

fun handleInput(event: InputEvent) {
    // Route input to overlays first
    val consumed = overlayManager.handleInput(event)

    // If not consumed, handle game input
    if (!consumed) {
        handleGameInput(event)
    }
}
```

### 3. Controlling Overlays

```kotlin
// Show pause menu
overlayManager.showOverlay("pause")

// Hide gameplay HUD
overlayManager.hideOverlay("gameplay")

// Toggle debug overlay (or use F3 key)
overlayManager.toggleOverlay("debug")

// Show results after song completes
overlayManager.hideOverlay("gameplay")
overlayManager.showOverlay("results")

// Check if input is blocked
if (overlayManager.hasInputBlocker()) {
    // Pause game input
}
```

## Overlay Details

### GameplayOverlay

**Constructor:**
```kotlin
GameplayOverlay(judgeEngine: JudgeEngine)
```

**Features:**
- Automatic judgment callback registration
- Animated judgment text (fade-out, scale)
- Combo pulse on Perfect/Good
- Color-coded statistics
- Non-blocking (allows game input)

**Display:**
- Score: Top center (7 digits, white)
- Accuracy: Top right (percentage, white)
- P/G/M counts: Top left (color-coded)
- Combo: Center (large, animated)
- Judgment: Center (fade-out)
- Max combo: Top left (below counts)

### PauseOverlay

**Constructor:**
```kotlin
PauseOverlay(
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onQuit: () -> Unit
)
```

**Controls:**
- Arrow Keys / W/S: Navigate
- Enter / Space: Select
- Escape: Resume

**Features:**
- Blocks game input
- Semi-transparent background
- Fade-in animation
- Keyboard and mouse support

### ResultsOverlay

**Constructor:**
```kotlin
ResultsOverlay(
    chart: Chart,
    judgeEngine: JudgeEngine,
    onRetry: () -> Unit,
    onQuit: () -> Unit
)
```

**Features:**
- Score count-up animation
- Color-coded grade
- Detailed statistics
- Chart information
- Retry/Quit options

**Controls:**
- Arrow Keys / A/D: Navigate
- Enter / Space: Select
- Mouse: Click buttons

### DebugOverlay

**Constructor:**
```kotlin
DebugOverlay(
    timeManager: TimeManager? = null,
    renderStats: RenderStats? = null
)
```

**Features:**
- FPS with color coding (green ≥60, orange ≥30, red <30)
- Frame time graph (last 100 frames)
- Render statistics
- Beat/time information
- Memory usage
- Toggle with F3 key

**Display:**
- Top-left corner
- Non-blocking
- Minimal performance impact

## Input System

### InputEvent Types

```kotlin
sealed class InputEvent {
    data class KeyPress(val keyCode: Int, val scanCode: Int, val mods: Int)
    data class KeyRelease(val keyCode: Int, val scanCode: Int, val mods: Int)
    data class MousePress(val button: Int, val x: Double, val y: Double, val mods: Int)
    data class MouseRelease(val button: Int, val x: Double, val y: Double, val mods: Int)
    data class MouseMove(val x: Double, val y: Double, val deltaX: Double, val deltaY: Double)
    data class Touch(val id: Int, val x: Double, val y: Double, val phase: TouchPhase)
}
```

### Input Routing

1. Events route from **top to bottom** (highest layer first)
2. If overlay **consumes** event, propagation stops
3. If overlay **blocks input**, propagation stops (even if not consumed)
4. Invisible overlays are skipped

### Example: Pause Menu

```kotlin
// When pause menu is visible:
// 1. PauseOverlay receives input first (layer 100)
// 2. PauseOverlay.blocksInput = true → game input blocked
// 3. Press ESC → PauseOverlay consumes → hide menu, resume game
```

## Overlay Layers

Standard layer constants in `OverlayLayer`:

```kotlin
const val BACKGROUND = 0      // Background overlays
const val GAMEPLAY = 10       // Gameplay UI
const val DEBUG = 20          // Debug overlays
const val PAUSE = 100         // Pause menu
const val RESULTS = 110       // Results screen
const val DIALOG = 200        // Dialogs and modals
const val CRITICAL = 1000     // Critical system overlays
```

**Higher layer = rendered on top**

## Font Requirement

All overlays use **cmdysj.ttf** font. Ensure it's loaded by the renderer:

```kotlin
// In renderer initialization
val font = loadFont("cmdysj.ttf")
renderer.setDefaultFont(font)
```

## Customization

### Custom Colors

All overlays use ARGB color format:

```kotlin
val goldColor = 0xFFFFD700.toInt()
val blueColor = 0xFF00BFFF.toInt()
val redColor = 0xFFFF4444.toInt()
```

### Custom Overlay

Create your own overlay by implementing `Overlay`:

```kotlin
class MyOverlay : Overlay {
    override var isVisible: Boolean = true
    override val blocksInput: Boolean = false

    override fun update(deltaMs: Double) {
        // Update logic
    }

    override fun render(renderer: GameRenderer, screenWidth: Int, screenHeight: Int) {
        // Rendering code
    }

    override fun onInput(event: InputEvent): Boolean {
        // Handle input, return true if consumed
        return false
    }
}
```

## Performance Considerations

1. **DebugOverlay**: Minimal overhead, safe to keep running
2. **GameplayOverlay**: Very lightweight, callback-based updates
3. **Invisible overlays**: No rendering cost, minimal update cost
4. **Text rendering**: Use batch rendering in GameRenderer for best performance

## Integration with Render System

Overlays use the `GameRenderer` interface:

```kotlin
interface GameRenderer {
    fun renderText(text: String, x: Float, y: Float, size: Float, color: Int, alignment: TextAlignment)
    fun renderRect(x: Float, y: Float, width: Float, height: Float, color: Int)
    fun renderRectOutline(x: Float, y: Float, width: Float, height: Float, thickness: Float, color: Int)
}
```

Ensure your renderer implementation supports these methods.

## Complete Example

```kotlin
fun main() {
    // Load chart and create systems
    val chart = loadChart("chart.json")
    val judgeEngine = JudgeEngine(chart)
    val timeManager = TimeManager(audioClock, chart.bpmProvider)
    val renderer = LWJGLRenderer()
    val renderStats = RenderStats()

    // Create overlays
    val overlayManager = OverlayManager()
    overlayManager.addOverlay("gameplay", GameplayOverlay(judgeEngine), OverlayLayer.GAMEPLAY)
    overlayManager.addOverlay("pause", PauseOverlay(
        onResume = { isPaused = false },
        onRestart = { restartLevel() },
        onQuit = { exitToMenu() }
    ), OverlayLayer.PAUSE)
    overlayManager.addOverlay("results", ResultsOverlay(
        chart = chart,
        judgeEngine = judgeEngine,
        onRetry = { restartLevel() },
        onQuit = { exitToMenu() }
    ), OverlayLayer.RESULTS)
    overlayManager.addOverlay("debug", DebugOverlay(timeManager, renderStats), OverlayLayer.DEBUG)

    // Game loop
    var lastTime = System.currentTimeMillis()
    while (!shouldClose) {
        val currentTime = System.currentTimeMillis()
        val deltaMs = (currentTime - lastTime).toDouble()
        lastTime = currentTime

        // Update
        if (!isPaused) {
            judgeEngine.update(timeManager.currentTimeMs)
        }
        overlayManager.update(deltaMs)

        // Render
        renderer.beginFrame()
        renderGame()
        overlayManager.render(renderer, screenWidth, screenHeight)
        renderer.endFrame()

        // Input
        pollEvents { event ->
            val consumed = overlayManager.handleInput(event)
            if (!consumed && !isPaused) {
                handleGameInput(event)
            }
        }
    }

    // Cleanup
    overlayManager.dispose()
    renderer.dispose()
}
```

## Future Enhancements

- [ ] Overlay transitions (slide, fade, scale)
- [ ] Customizable themes and colors
- [ ] Localization support
- [ ] Touchscreen gesture support
- [ ] Replay viewer overlay
- [ ] Settings overlay
- [ ] Chart selection overlay
- [ ] Achievement notifications

---

**Status:** ✅ Complete and ready for use

**Dependencies:**
- `core.judge.JudgeEngine`
- `core.chart.Chart`
- `core.timing.TimeManager`
- `render.api.GameRenderer`
- `render.api.RenderStats`

**Font:** cmdysj.ttf (must be loaded by renderer)
