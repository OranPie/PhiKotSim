# Hit Effect Animation System

This package provides the animation system for hit effects in PhiKotSim.

## Overview

Hit effects are visual feedback shown when a player successfully hits a note. They consist of:
- **Sprite atlas**: Grid of animation frames
- **Configuration**: Timing, scaling, and color settings
- **Instances**: Active hit effect animations being played

## Components

### HitEffectConfig

Configuration for hit effect animations, loaded from resource pack metadata.

```kotlin
val config = HitEffectConfig(
    gridX = 6,           // 6 columns
    gridY = 10,          // 10 rows
    durationMs = 420,    // 420ms total duration
    scale = 1.0,         // No scaling
    rotate = false,      // Don't rotate with judge line
    tinted = true,       // Apply judgment color tint
    hideParticles = false,
    colorPerfect = RGBA(255, 236, 160, 235),
    colorGood = RGBA(180, 225, 255, 235)
)
```

**Key Properties:**
- `gridX`, `gridY`: Sprite atlas dimensions
- `durationMs`: Total animation duration
- `totalFrames`: Computed as `gridX * gridY`
- `msPerFrame`: Frame duration (durationMs / totalFrames)

**Methods:**
- `getFrameAt(elapsedMs)`: Get frame index for a given time
- `isComplete(elapsedMs)`: Check if animation is finished

### HitEffectInstance

Represents an active hit effect animation.

```kotlin
val instance = HitEffectInstance(
    startTimeMs = currentTimeMs,
    posX = 0.5,          // Normalized screen position
    posY = 0.5,
    rotation = 0.0,      // Degrees
    color = RGBA.PERFECT,
    scale = 1.0
)
```

**Methods:**
- `getElapsedMs(currentTimeMs)`: Get elapsed time since start
- `shouldRemove(currentTimeMs, config)`: Check if animation is complete
- `getCurrentFrame(currentTimeMs, config)`: Get current frame index

### RGBA Color

Represents colors with alpha channel.

```kotlin
// Predefined colors
val perfect = RGBA.PERFECT  // Yellow glow
val good = RGBA.GOOD        // Blue glow

// Parse from hex
val custom = RGBA.from0xAARRGGBB(0xFFFF0000)  // Red
val fromHex = RGBA.fromHex("0xFFFF0000")

// Create manually
val color = RGBA(r = 255, g = 0, b = 0, a = 255)

// Convert to hex
val hex = color.to0xAARRGGBB()  // 0xFFFF0000
```

## Usage Example

### Setting Up Hit Effects

```kotlin
import core.resource.ResourcePackLoader
import core.resource.animation.*

// Load resource pack
val pack = ResourcePackLoader().load("pack.zip")
val config = pack.hitEffectConfig

// Load and slice sprite atlas
val atlasImage = ImageUtils.decodeImage(pack.hitFxAtlas!!)
val frames = ImageUtils.sliceHitEffectAtlas(
    atlas = atlasImage,
    gridX = config.gridX,
    gridY = config.gridY
)

// Store frames for rendering
val hitEffectFrames: List<BufferedImage> = frames
```

### Creating Hit Effects

```kotlin
// When a note is hit
fun onNoteHit(note: Note, judgment: Judgment, position: Pair<Double, Double>) {
    val color = when (judgment) {
        Judgment.PERFECT -> config.colorPerfect
        Judgment.GOOD -> config.colorGood
        else -> return  // No effect for miss
    }

    val instance = HitEffectInstance(
        startTimeMs = currentTimeMs,
        posX = position.first,
        posY = position.second,
        rotation = if (config.rotate) judgeLine.rotation else 0.0,
        color = color,
        scale = config.scale
    )

    activeHitEffects.add(instance)
}
```

### Rendering Hit Effects

```kotlin
// In the render loop
fun renderHitEffects(currentTimeMs: Double) {
    val iterator = activeHitEffects.iterator()

    while (iterator.hasNext()) {
        val instance = iterator.next()

        // Remove completed animations
        if (instance.shouldRemove(currentTimeMs, config)) {
            iterator.remove()
            continue
        }

        // Get current frame
        val frameIndex = instance.getCurrentFrame(currentTimeMs, config)
        val frame = hitEffectFrames[frameIndex]

        // Apply tinting if enabled
        val finalFrame = if (config.tinted) {
            ImageUtils.tintImage(frame, instance.color)
        } else {
            frame
        }

        // Render at position
        renderImage(
            image = finalFrame,
            x = instance.posX,
            y = instance.posY,
            rotation = instance.rotation,
            scale = instance.scale
        )
    }
}
```

### Frame Interpolation

For smoother animations, you can interpolate between frames:

```kotlin
fun renderHitEffectsSmooth(currentTimeMs: Double) {
    for (instance in activeHitEffects) {
        val elapsed = instance.getElapsedMs(currentTimeMs)
        val frameFloat = elapsed / config.msPerFrame
        val frame1 = frameFloat.toInt().coerceIn(0, config.totalFrames - 1)
        val frame2 = (frame1 + 1).coerceIn(0, config.totalFrames - 1)
        val blend = frameFloat - frame1

        // Blend between frame1 and frame2 with blend factor
        val blended = blendImages(
            hitEffectFrames[frame1],
            hitEffectFrames[frame2],
            blend
        )

        renderImage(blended, instance.posX, instance.posY)
    }
}
```

## Animation Timeline

```
Frame:  0    1    2    3    ...    57   58   59
Time:   0ms  7ms  14ms 21ms  ...   399  406  413ms
        ↑                                      ↑
     Start                                   End (420ms)
```

For a 6x10 grid (60 frames) with 420ms duration:
- Frame duration: 420 / 60 = 7ms per frame
- Frame rate: ~143 FPS

## Color System

### Color Format

Colors use 32-bit ARGB format: `0xAARRGGBB`

```
0xFF  EC  EC  A0
 ↑    ↑   ↑   ↑
 |    |   |   └─ Blue (160)
 |    |   └───── Green (236)
 |    └───────── Red (236)
 └────────────── Alpha (255)
```

### Judgment Colors

**Perfect (Yellow Glow):**
- Hex: `0xFFECECA0`
- RGB: (236, 236, 160)
- Effect: Warm, rewarding yellow

**Good (Blue Glow):**
- Hex: `0xB4E1FFEB`
- RGB: (225, 255, 235)
- Effect: Cool, encouraging blue

### Custom Colors

```yaml
# Hot colors
colorPerfect: 0xFFFF4500  # Orange-red
colorGood: 0xFFFFD700     # Gold

# Cool colors
colorPerfect: 0xFF00CED1  # Dark turquoise
colorGood: 0xFF87CEEB     # Sky blue

# Pastel colors
colorPerfect: 0xFFFFB6C1  # Light pink
colorGood: 0xFFE0BBE4     # Lavender
```

## Performance Optimization

### Pre-tinting Frames

Instead of tinting on every frame, pre-tint for each judgment:

```kotlin
// Setup phase
val perfectFrames = frames.map { ImageUtils.tintImage(it, config.colorPerfect) }
val goodFrames = frames.map { ImageUtils.tintImage(it, config.colorGood) }

// Render phase (much faster)
val frameSet = when (instance.color) {
    config.colorPerfect -> perfectFrames
    config.colorGood -> goodFrames
    else -> frames
}
renderImage(frameSet[frameIndex], instance.posX, instance.posY)
```

### Frame Pooling

Reuse instance objects to reduce allocations:

```kotlin
class HitEffectPool {
    private val pool = mutableListOf<HitEffectInstance>()

    fun acquire(
        startTimeMs: Double,
        posX: Double,
        posY: Double,
        rotation: Double,
        color: RGBA,
        scale: Double
    ): HitEffectInstance {
        return if (pool.isNotEmpty()) {
            pool.removeAt(pool.size - 1).copy(
                startTimeMs = startTimeMs,
                posX = posX,
                posY = posY,
                rotation = rotation,
                color = color,
                scale = scale
            )
        } else {
            HitEffectInstance(startTimeMs, posX, posY, rotation, color, scale)
        }
    }

    fun release(instance: HitEffectInstance) {
        pool.add(instance)
    }
}
```

### Culling

Don't render hit effects outside the visible area:

```kotlin
fun isVisible(instance: HitEffectInstance): Boolean {
    return instance.posX in 0.0..1.0 && instance.posY in 0.0..1.0
}

// Only render visible effects
activeHitEffects.filter { isVisible(it) }.forEach { render(it) }
```

## Advanced Features

### Rotation with Judge Line

When `hitFxRotate = true`, hit effects rotate with the judge line:

```kotlin
val instance = HitEffectInstance(
    // ... other params
    rotation = judgeLine.evaluateAtBeat(beat).rotate
)
```

### Scale Animation

Add dynamic scaling for more impact:

```kotlin
val elapsed = instance.getElapsedMs(currentTimeMs)
val progress = elapsed / config.durationMs
val scale = instance.scale * (1.0 + 0.3 * progress)  // Grow 30% over time
```

### Fade Out

Add fade-out effect:

```kotlin
val elapsed = instance.getElapsedMs(currentTimeMs)
val progress = elapsed / config.durationMs
val alpha = (1.0 - progress).coerceIn(0.0, 1.0)
renderImageWithAlpha(frame, instance.posX, instance.posY, alpha)
```

### Particle Effects

Additional particle effects (when not hidden):

```kotlin
if (!config.hideParticles) {
    val particleCount = 8
    for (i in 0 until particleCount) {
        val angle = (i * 360.0 / particleCount) + instance.rotation
        val distance = elapsed * 0.001  // Move outward
        val particleX = instance.posX + cos(angle) * distance
        val particleY = instance.posY + sin(angle) * distance
        renderParticle(particleX, particleY, instance.color)
    }
}
```

## Integration

### With Judgment System

```kotlin
// In core.judge package
fun onJudgment(note: Note, judgment: Judgment, hitTimeMs: Double) {
    val notePos = calculateNotePosition(note, hitTimeMs)
    val color = when (judgment) {
        Judgment.PERFECT -> hitEffectConfig.colorPerfect
        Judgment.GOOD -> hitEffectConfig.colorGood
        else -> return
    }

    spawnHitEffect(notePos, color, hitTimeMs)
}
```

### With Resource System

The animation system integrates seamlessly with the resource pack system:

```kotlin
val pack = ResourcePackLoader().load("pack.zip")
val config = pack.hitEffectConfig  // Automatically converted
val frames = loadAndSliceAtlas(pack.hitFxAtlas!!, config)
```

## File Structure

```
core/resource/animation/
├── HitEffect.kt           # Core animation classes
├── README.md              # This file
└── example_info.yml       # Example configuration
```

## See Also

- [Resource Pack System](../README.md) - Complete resource pack documentation
- [Image Utils](../ImageUtils.kt) - Image processing utilities
- [Resource Pack Loader](../ResourcePackLoader.kt) - Loading system
