# Resource Pack System

This package provides a flexible resource pack system for loading and managing game assets including textures, sound effects, and animations.

## Overview

Resource packs are distributed as ZIP archives containing:
- **Textures**: Note sprites, hit effects, UI elements
- **Sound Effects**: Audio files for game feedback
- **Configuration**: Metadata and customization settings

## Resource Pack Structure

```
resource_pack.zip
├── info.yml                 # Metadata and configuration
├── click.png                # Tap note texture
├── click_mh.png            # Highlighted tap note
├── drag.png                # Drag note texture
├── drag_mh.png             # Highlighted drag note
├── flick.png               # Flick note texture
├── flick_mh.png            # Highlighted flick note
├── hold.png                # Hold note atlas (tail|body|head)
├── hold_mh.png             # Highlighted hold note atlas
├── hit_fx.png              # Hit effect sprite atlas
├── click.ogg               # Tap sound effect
├── drag.ogg                # Drag sound effect
├── flick.ogg               # Flick sound effect
└── ending.ogg              # Ending sound effect
```

## Configuration (info.yml)

```yaml
# Basic metadata
name: "My Resource Pack"
version: "1.0.0"
author: "Your Name"
description: "A beautiful resource pack"

# Note scaling (width, height multiplier)
noteScale: [0.25, 0.25]

# Hit effect configuration
hitFx: [6, 10]              # Grid dimensions (columns, rows)
hitFxDuration: 0.42         # Animation duration in seconds
hitFxScale: 1.0             # Scale multiplier
hitFxRotate: false          # Rotate with judge line
hitFxTinted: true           # Tint based on judgment
hideParticles: false        # Hide particle effects

# Colors (0xAARRGGBB format)
colorPerfect: 0xFFECECA0    # Perfect judgment color
colorGood: 0xB4E1FFEB       # Good judgment color

# Hold note atlas configuration
holdAtlas: [50, 50]         # [tailHeight, headHeight] in pixels
holdAtlasMH: [50, 110]      # Highlighted variant
holdKeepHead: false         # Keep head sprite visible
holdRepeat: false           # Repeat body texture
holdCompact: true           # Use compact rendering
```

## Color Format

Colors are specified in `0xAARRGGBB` hexadecimal format:
- `AA`: Alpha channel (00-FF)
- `RR`: Red channel (00-FF)
- `GG`: Green channel (00-FF)
- `BB`: Blue channel (00-FF)

**Examples:**
- `0xFFECECA0` = RGBA(255, 236, 160, 235) - Perfect yellow
- `0xB4E1FFEB` = RGBA(180, 225, 255, 235) - Good blue

## Hold Note Atlas

Hold notes use a vertical atlas layout:

```
┌─────────────┐
│   Tail      │ ← tailHeight pixels
├─────────────┤
│             │
│   Body      │ ← Remaining pixels
│             │
├─────────────┤
│   Head      │ ← headHeight pixels
└─────────────┘
```

The body section is stretched to match the hold note duration.

## Hit Effect Atlas

Hit effects use a grid-based sprite atlas:

```
┌───┬───┬───┬───┬───┬───┐  ← gridX columns
├───┼───┼───┼───┼───┼───┤
├───┼───┼───┼───┼───┼───┤
├───┼───┼───┼───┼───┼───┤
...
└───┴───┴───┴───┴───┴───┘
↑ gridY rows
```

Frames are played in row-major order (left to right, top to bottom).

## Usage

### Loading a Resource Pack

```kotlin
import core.resource.ResourcePackLoader

val loader = ResourcePackLoader()
val pack = loader.load("path/to/resource_pack.zip")

// Access metadata
println("Pack: ${pack.meta.name} v${pack.meta.version}")
println("Author: ${pack.meta.author}")

// Get hit effect configuration
val hitFxConfig = pack.hitEffectConfig
println("Hit effect duration: ${hitFxConfig.durationMs}ms")
println("Total frames: ${hitFxConfig.totalFrames}")
```

### Accessing Textures

```kotlin
// Get note textures
val tapTexture = pack.getTexture(NoteTexture.TAP)
val dragTexture = pack.getTexture(NoteTexture.DRAG)
val flickTexture = pack.getTexture(NoteTexture.FLICK)

// Get hold note parts
val holdBody = pack.getTexture(NoteTexture.HOLD_BODY)
val holdHead = pack.getTexture(NoteTexture.HOLD_HEAD)
val holdTail = pack.getTexture(NoteTexture.HOLD_TAIL)

// Get hit effect atlas
val hitFxAtlas = pack.hitFxAtlas
```

### Accessing Sound Effects

```kotlin
// Get sound effect bytes
val tapSound = pack.getSoundEffect(SoundEffect.TAP)
val dragSound = pack.getSoundEffect(SoundEffect.DRAG)
val flickSound = pack.getSoundEffect(SoundEffect.FLICK)

// Check if sound exists
if (pack.hasSoundEffect(SoundEffect.ENDING)) {
    val endingSound = pack.getSoundEffect(SoundEffect.ENDING)
    // Play ending sound
}
```

### Image Processing

```kotlin
import core.resource.ImageUtils

// Decode image from bytes
val image = ImageUtils.decodeImage(tapTexture!!)

// Scale image
val scaled = ImageUtils.scaleImage(image, scaleX = 0.5, scaleY = 0.5)

// Slice hold atlas
val holdImage = ImageUtils.decodeImage(pack.getTexture(NoteTexture.HOLD_BODY)!!)
val sliced = ImageUtils.sliceHoldAtlas(
    image = holdImage,
    tailHeight = pack.meta.holdAtlas.first,
    headHeight = pack.meta.holdAtlas.second
)

// Access sliced parts
val tail = sliced.tail
val body = sliced.body
val head = sliced.head

// Slice hit effect atlas into frames
val hitFxImage = ImageUtils.decodeImage(pack.hitFxAtlas!!)
val frames = ImageUtils.sliceHitEffectAtlas(
    atlas = hitFxImage,
    gridX = pack.meta.hitFx.first,
    gridY = pack.meta.hitFx.second
)

// Tint image with color
val tinted = ImageUtils.tintImage(
    image = frames[0],
    color = pack.hitEffectConfig.colorPerfect
)
```

### Hit Effect Animation

```kotlin
import core.resource.animation.HitEffectInstance
import core.resource.animation.RGBA

// Create hit effect instance
val hitEffect = HitEffectInstance(
    startTimeMs = currentTimeMs,
    posX = 0.5,
    posY = 0.5,
    rotation = 0.0,
    color = RGBA.PERFECT,
    scale = 1.0
)

// Update and render in game loop
val config = pack.hitEffectConfig
val elapsed = hitEffect.getElapsedMs(currentTimeMs)
val frameIndex = hitEffect.getCurrentFrame(currentTimeMs, config)

// Render frame at frameIndex
if (!hitEffect.shouldRemove(currentTimeMs, config)) {
    renderFrame(frames[frameIndex], hitEffect.posX, hitEffect.posY)
}
```

## Creating Resource Packs

1. **Prepare Assets**:
   - Create note textures (PNG format with transparency)
   - Create hold note atlas (vertical layout: tail|body|head)
   - Create hit effect sprite atlas (grid layout)
   - Prepare sound effects (OGG format recommended)

2. **Configure info.yml**:
   - Set metadata (name, version, author)
   - Configure scaling and dimensions
   - Set colors for hit effects
   - Define atlas layouts

3. **Package as ZIP**:
   ```bash
   zip -r my_pack.zip info.yml *.png *.ogg
   ```

4. **Test**:
   ```kotlin
   val pack = ResourcePackLoader().load("my_pack.zip")
   // Test loading and rendering
   ```

## Default Values

If `info.yml` is missing or incomplete, these defaults are used:

```kotlin
ResourcePackMeta(
    name = "Default",
    version = "1.0",
    author = "Unknown",
    noteScale = Pair(0.25, 0.25),
    hitFx = Pair(6, 10),
    hitFxDuration = 0.42,
    hitFxScale = 1.0,
    hitFxRotate = false,
    hitFxTinted = true,
    hideParticles = false,
    colorPerfect = 0xFFECECA0L,
    colorGood = 0xB4E1FFEBL,
    holdAtlas = Pair(50, 50),
    holdAtlasMH = Pair(50, 110),
    holdKeepHead = false,
    holdRepeat = false,
    holdCompact = true
)
```

## Advanced Features

### Custom Easing

Hit effect animations use linear playback by default. Custom easing can be implemented in the renderer:

```kotlin
val progress = elapsed / config.durationMs.toDouble()
val eased = Easing.ease(progress, easingType = 2)  // Use existing easing system
val frameIndex = (eased * config.totalFrames).toInt()
```

### Dynamic Tinting

Hit effects can be tinted based on judgment accuracy:

```kotlin
val color = when (judgment) {
    Judgment.PERFECT -> config.colorPerfect
    Judgment.GOOD -> config.colorGood
    else -> RGBA(255, 255, 255, 255)
}

val tinted = ImageUtils.tintImage(frame, color)
```

### Hold Note Rendering

Hold notes require special rendering logic:

```kotlin
// Calculate hold length
val holdDuration = note.endTime.value - note.startTime.value
val holdLength = calculateHoldLength(holdDuration, noteSpeed)

// Render parts
renderImage(tail, x, y)
val bodyRepeated = if (meta.holdRepeat) {
    ImageUtils.repeatVertical(body, holdLength)
} else {
    ImageUtils.scaleImage(body, 1.0, holdLength / body.height.toDouble())
}
renderImage(bodyRepeated, x, y + tail.height)
renderImage(head, x, y + tail.height + holdLength)
```

## ResourceContext Integration

`ResourceContext` bridges resource packs and the rendering system:

```kotlin
import core.resource.ResourceContext

// Load pack and create context
val pack = ResourcePackLoader().load("pack.zip")
val renderContext = renderer.getContext()
val resourceContext = ResourceContext(pack, renderContext)

// Load all textures into renderer
resourceContext.loadAllTextures()

// Get loaded textures
val tapTexture = resourceContext.getTapTexture()
val dragTexture = resourceContext.getDragTexture(highlighted = true)
val hitFxAtlas = resourceContext.getHitEffectAtlas()

// Get texture by note type
val texture = resourceContext.getTextureForNoteType(noteType = 1) // TAP

// Statistics
val stats = resourceContext.getStats()
println(stats.toDebugString())

// Cleanup
resourceContext.unloadAll()
```

## ResourceManager Usage

`ResourceManager` provides high-level resource management:

```kotlin
import core.resource.ResourceManager

// Create manager with renderer and audio player
val manager = ResourceManager(renderContext, audioPlayer)

// Load resource pack
manager.loadPack("default.zip")

// Get textures
val tapTexture = manager.getTapTexture()
val holdBody = manager.getHoldBodyTexture(highlighted = false)
val hitFxAtlas = manager.getHitEffectAtlas()

// Get and play sounds
val tapSound = manager.getTapSound()
manager.playSound(tapSound, volume = 0.8)

// Or play by note type
manager.playSoundForNoteType(noteType = 1, volume = 1.0)

// Check status
if (manager.isPackLoaded()) {
    val meta = manager.getMeta()
    println("Loaded: ${meta?.name} v${meta?.version}")
}

// Statistics
println(manager.getStats().toDebugString())

// Cleanup
manager.dispose()
```

## ResourcePackBuilder

Create resource packs programmatically:

```kotlin
import core.resource.ResourcePackBuilder

ResourcePackBuilder("My Custom Pack")
    .version("1.0.0")
    .author("Your Name")
    .description("A custom resource pack")
    .noteScale(0.3, 0.3)
    .addTexture(NoteTexture.TAP, "assets/click.png")
    .addTexture(NoteTexture.DRAG, "assets/drag.png")
    .addTexture(NoteTexture.FLICK, "assets/flick.png")
    .addHitFxAtlas("assets/hit_fx.png", gridX = 6, gridY = 10)
    .addSound(SoundEffect.TAP, "audio/click.ogg")
    .addSound(SoundEffect.DRAG, "audio/drag.ogg")
    .hitFxDuration(0.42)
    .hitFxTinted(true)
    .colorPerfect(0xFFFFD700L)
    .colorGood(0xFF00BFFFL)
    .build("output/MyPack.zip")
```

## Complete Integration Example

Full example with renderer, audio, and resources:

```kotlin
// Setup renderer and audio
val renderer = LWJGLRenderer()
renderer.initialize(1920, 1080)
val renderContext = renderer.getContext()
val audioPlayer = MyAudioPlayer()

// Create resource manager
val resourceManager = ResourceManager(renderContext, audioPlayer)

// Load resource pack
if (resourceManager.loadPack("packs/default.zip")) {
    println("Pack loaded successfully!")

    // Access resources
    val tapTexture = resourceManager.getTapTexture()
    val hitFxConfig = resourceManager.getHitEffectConfig()

    // In game loop - render note
    if (tapTexture != null) {
        renderer.renderSprite(
            texture = tapTexture,
            x = noteX,
            y = noteY,
            width = 100f,
            height = 100f
        )
    }

    // In game loop - play sound
    if (noteHit) {
        resourceManager.playSoundForNoteType(note.type, volume = 1.0)
    }

    // Statistics
    val stats = resourceManager.getStats()
    println("Textures loaded: ${stats.texturesLoaded}")
    println("Sounds loaded: ${stats.soundsLoaded}")
}

// Cleanup
resourceManager.dispose()
renderer.dispose()
```

## Dependencies

- **SnakeYAML**: YAML parsing (`org.yaml:snakeyaml`)
- **Java ImageIO**: Built-in image processing
- **Java AWT**: Image manipulation utilities

## Backend-Specific Loading

Resource packs provide raw bytes for maximum flexibility. Each rendering backend implements texture loading via `RenderContext`:

```kotlin
// Backend implements RenderContext.loadTexture()
interface RenderContext {
    fun loadTexture(data: ByteArray, name: String): Texture
}

// JavaFX backend example
class JavaFXContext : RenderContext {
    override fun loadTexture(data: ByteArray, name: String): Texture {
        val image = Image(ByteArrayInputStream(data))
        return JavaFXTexture(image)
    }
}

// LWJGL backend example
class GLContext : RenderContext {
    override fun loadTexture(data: ByteArray, name: String): Texture {
        val buffer = STBImage.stbi_load_from_memory(...)
        val textureId = glGenTextures()
        // ... OpenGL texture upload
        return GLTexture(textureId, width, height)
    }
}
```

## Performance Tips

1. **Cache decoded images**: Don't decode the same texture multiple times
2. **Preload resources**: Load all assets during initialization
3. **Use texture atlases**: Combine multiple textures to reduce draw calls
4. **Compress ZIP**: Use ZIP compression to reduce file size
5. **Optimize image sizes**: Use appropriate resolutions for target display

## Error Handling

The loader handles missing files gracefully:

```kotlin
val pack = loader.load("pack.zip")

// Check if texture exists
if (pack.hasTexture(NoteTexture.TAP)) {
    val texture = pack.getTexture(NoteTexture.TAP)
    // Use texture
} else {
    // Use fallback texture
}
```

## File Format Support

- **Images**: PNG (recommended), JPG, GIF
- **Audio**: OGG (recommended), WAV, MP3
- **Configuration**: YAML (`.yml` or `.yaml`)

## Module Overview

| File | Purpose | Status |
|------|---------|--------|
| `ResourcePack.kt` | Data classes for pack metadata and structure | ✅ Complete |
| `ResourcePackLoader.kt` | Load packs from ZIP files | ✅ Complete |
| `ResourceContext.kt` | Bridge between packs and renderer | ✅ Complete |
| `ResourceManager.kt` | High-level resource management | ✅ Complete |
| `ResourcePackBuilder.kt` | Programmatic pack creation | ✅ Complete |
| `ImageUtils.kt` | Image processing utilities | ✅ Complete |

## Future Enhancements

- [ ] Video backgrounds support
- [ ] Animated textures (sprite sheets for notes)
- [ ] Shader-based effects configuration
- [ ] Dynamic resource loading (lazy loading)
- [ ] Resource pack hot-reloading (dev mode)
- [ ] Resource pack validation tool
- [ ] Multi-pack blending/layering
- [ ] Resource pack marketplace format

---

**Status:** ✅ Complete and production-ready

**Integration:** Works with `render.api` and `core.audio` systems
