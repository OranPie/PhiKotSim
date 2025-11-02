# LWJGL Renderer

High-performance OpenGL 3.3+ renderer implementation using LWJGL 3.

## Features

✅ **Implemented:**
- OpenGL 3.3 Core Profile
- GLFW window management
- Efficient sprite batch rendering (10,000 sprites/batch)
- Texture loading (PNG, JPG via STB Image)
- Shader compilation and management
- Resource management (textures, shaders)
- Game object rendering (notes, judge lines, hit effects, particles)
- Basic shape rendering (rectangles, outlines)
- Orthographic 2D projection
- Alpha blending
- Rotation and scaling support

⏳ **TODO:**
- Text rendering with font atlas
- Advanced blending modes
- Post-processing effects
- Framebuffer support

## Architecture

```
LWJGLRenderer (Renderer)
  ├─ GLContext (RenderContext)
  │   ├─ Texture management
  │   └─ Shader management
  ├─ SpriteBatch
  │   └─ Efficient batched rendering
  └─ LWJGLGameRenderer (GameRenderer)
      └─ High-level game object rendering

Low-level components:
  ├─ GLTexture (Texture)
  ├─ GLShader (Shader)
  └─ Shaders (GLSL 330 core)
```

## Quick Start

### 1. Initialize Renderer

```kotlin
import render.lwjgl.LWJGLRenderer
import render.lwjgl.LWJGLGameRenderer

// Create and initialize renderer
val renderer = LWJGLRenderer()
renderer.initialize(1920, 1080)

// Get rendering context
val context = renderer.getContext()

// Create game renderer
val gameRenderer = LWJGLGameRenderer(renderer)
```

### 2. Load Resources

```kotlin
import core.resource.ResourceManager

// Create resource manager
val resourceManager = ResourceManager(context, audioPlayer)

// Load resource pack
resourceManager.loadPack("packs/default.zip")

// Get textures
val tapTexture = resourceManager.getTapTexture()
val hitFxAtlas = resourceManager.getHitEffectAtlas()
```

### 3. Game Loop

```kotlin
// Main game loop
while (!renderer.shouldClose()) {
    // Begin frame
    renderer.beginFrame()

    // Begin game rendering
    gameRenderer.begin()

    // Render notes
    notes.forEach { (note, renderInfo) ->
        val texture = resourceManager.getTextureForNoteType(note.type)
        if (texture != null) {
            gameRenderer.renderNote(note, renderInfo, texture, isHighlighted = false)
        }
    }

    // Render hit effects
    hitEffects.forEach { effect ->
        if (hitFxAtlas != null) {
            gameRenderer.renderHitEffect(effect, hitFxAtlas, hitFxConfig)
        }
    }

    // Render UI
    gameRenderer.renderText("Score: 1000000", x = 960f, y = 1000f, size = 48f)
    gameRenderer.renderRect(x = 10f, y = 10f, width = 200f, height = 50f, color = 0x80000000.toInt())

    // End game rendering
    gameRenderer.end()

    // End frame
    renderer.endFrame()
}

// Cleanup
gameRenderer.dispose()
renderer.dispose()
```

## Components

### LWJGLRenderer

Main renderer class implementing `Renderer` interface.

**Features:**
- GLFW window creation
- OpenGL context initialization
- Frame lifecycle (beginFrame/endFrame)
- Clear color management
- Window management

**API:**
```kotlin
val renderer = LWJGLRenderer()

// Initialization
renderer.initialize(width, height)

// Frame lifecycle
renderer.beginFrame()  // Clear screen
// ... rendering ...
renderer.endFrame()    // Swap buffers

// Configuration
renderer.setClearColor(0f, 0f, 0f, 1f)
renderer.resize(1920, 1080)
renderer.setWindowTitle("PhiKotSim")

// Queries
val context = renderer.getContext()
val window = renderer.getWindow()
val shouldClose = renderer.shouldClose()

// Cleanup
renderer.dispose()
```

### GLContext

OpenGL rendering context implementing `RenderContext` interface.

**Features:**
- Texture loading and management
- Shader compilation and caching
- Orthographic projection matrix
- Viewport management

**API:**
```kotlin
val context = renderer.getContext()

// Load textures
val texture = context.loadTexture(pngBytes, "my_texture")
val texture2 = context.loadTextureFromFile("image.png", "image")

// Get textures
val tex = context.getTexture("my_texture")
context.unloadTexture("my_texture")

// Create shaders
val shader = context.createShader(vertexSrc, fragmentSrc)

// Get default shaders
val spriteShader = (context as GLContext).getDefaultSpriteShader()
val textShader = (context as GLContext).getTextShader()

// Projection
val projMatrix = context.getProjectionMatrix()
val (width, height) = context.getViewportSize()
```

### SpriteBatch

Efficient batched sprite renderer.

**Features:**
- Batch up to 10,000 sprites
- Automatic texture switching
- Rotation and scaling
- Color tinting (ARGB)
- UV coordinate support for atlases

**API:**
```kotlin
val batch = SpriteBatch(context, maxSprites = 10000)

batch.begin(stats)

// Draw sprite with rotation
batch.draw(
    texture = myTexture,
    x = 100f, y = 100f,
    width = 64f, height = 64f,
    color = 0xFFFFFFFF.toInt(),
    rotation = 45f,
    originX = 32f, originY = 32f
)

// Draw sprite without rotation (faster)
batch.drawSimple(
    texture = myTexture,
    x = 200f, y = 200f,
    width = 64f, height = 64f,
    color = 0xFF00FFFF.toInt()
)

// Draw atlas region
batch.drawSimple(
    texture = atlas,
    x = 300f, y = 300f,
    width = 64f, height = 64f,
    u = 0f, v = 0f,
    u2 = 0.25f, v2 = 0.25f  // First quarter of texture
)

batch.end()
batch.dispose()
```

### LWJGLGameRenderer

High-level game object renderer implementing `GameRenderer` interface.

**API:**
```kotlin
val gameRenderer = LWJGLGameRenderer(renderer)

gameRenderer.begin()

// Render note
gameRenderer.renderNote(note, renderInfo, texture, isHighlighted = false)

// Render hold note
gameRenderer.renderHoldNote(
    note, headInfo, tailInfo,
    headTexture, bodyTexture, tailTexture,
    isHighlighted = false
)

// Render judge line
gameRenderer.renderJudgeLine(lineState, lineTexture)

// Render hit effect
gameRenderer.renderHitEffect(effect, atlas, config)

// Render particle
gameRenderer.renderParticle(particle, particleTexture)

// Render UI elements
gameRenderer.renderText("Hello", x = 100f, y = 100f, size = 24f, color = 0xFFFFFFFF.toInt())
gameRenderer.renderRect(x = 0f, y = 0f, width = 100f, height = 50f, color = 0x80000000.toInt())
gameRenderer.renderRectOutline(x = 10f, y = 10f, width = 200f, height = 100f, thickness = 2f)

gameRenderer.end()
```

### GLTexture

OpenGL texture wrapper.

**Features:**
- STB Image loading (PNG, JPG, etc.)
- Automatic RGBA conversion
- Configurable filtering and wrapping
- RAII lifecycle management

**API:**
```kotlin
// Load from bytes
val texture = GLTexture.fromBytes(
    data = pngBytes,
    minFilter = GL_LINEAR,
    magFilter = GL_LINEAR,
    wrapS = GL_CLAMP_TO_EDGE,
    wrapT = GL_CLAMP_TO_EDGE
)

// Load from file
val texture2 = GLTexture.fromFile("image.png")

// Create empty texture
val framebufferTexture = GLTexture.createEmpty(
    width = 1920,
    height = 1080,
    format = GL_RGBA
)

// Use texture
texture.bind()
texture.bind(unit = 0)  // Bind to specific texture unit
// ... rendering ...
texture.unbind()

// Properties
val width = texture.width
val height = texture.height
val textureId = texture.id as Int

// Cleanup
texture.dispose()
```

### GLShader

OpenGL shader program wrapper.

**Features:**
- GLSL shader compilation
- Automatic link and validation
- Uniform caching
- Built-in default shaders

**API:**
```kotlin
// Create shader
val shader = GLShader(vertexSource, fragmentSource)

// Or use defaults
val spriteShader = GLShader.createDefaultSpriteShader()
val textShader = GLShader.createTextShader()

// Use shader
shader.bind()

// Set uniforms
shader.setInt("u_texture", 0)
shader.setFloat("u_time", 1.5f)
shader.setVec2("u_position", 100f, 200f)
shader.setVec4("u_color", 1f, 0f, 0f, 1f)
shader.setMat4("u_projection", projectionMatrix)

shader.unbind()

// Cleanup
shader.dispose()
```

## Coordinate System

**Screen Space:**
- Origin: Bottom-left (0, 0)
- X-axis: Left to right (0 to width)
- Y-axis: Bottom to top (0 to height)
- Projection: Orthographic 2D

**Game Space (Phigros normalized):**
- Origin: Center (0.5, 0.5)
- Range: 0.0 to 1.0 in both axes
- Conversion: `screenX = gameX * screenWidth`

## Shaders

### Default Sprite Shader

**Vertex Shader:**
```glsl
#version 330 core

layout(location = 0) in vec2 a_position;
layout(location = 1) in vec2 a_texCoord;
layout(location = 2) in vec4 a_color;

uniform mat4 u_projection;

out vec2 v_texCoord;
out vec4 v_color;

void main() {
    gl_Position = u_projection * vec4(a_position, 0.0, 1.0);
    v_texCoord = a_texCoord;
    v_color = a_color;
}
```

**Fragment Shader:**
```glsl
#version 330 core

in vec2 v_texCoord;
in vec4 v_color;

uniform sampler2D u_texture;

out vec4 fragColor;

void main() {
    vec4 texColor = texture(u_texture, v_texCoord);
    fragColor = texColor * v_color;
}
```

### Vertex Format

SpriteBatch uses the following vertex format:

```
Vertex (8 floats = 32 bytes):
  - position:  vec2 (x, y)
  - texCoord:  vec2 (u, v)
  - color:     vec4 (r, g, b, a)
```

## Performance

**Rendering Statistics:**

Available via `renderer.stats`:
```kotlin
val stats = renderer.stats
println("Draw calls: ${stats.drawCalls}")
println("Vertices: ${stats.verticesRendered}")
println("Texture swaps: ${stats.texturesSwapped}")
println("Batch flushes: ${stats.batchFlushes}")
```

**Optimization Tips:**

1. **Minimize texture switches** - Group sprites by texture
2. **Use texture atlases** - Combine multiple textures into one
3. **Batch rendering** - Use SpriteBatch instead of individual draw calls
4. **Avoid state changes** - Minimize shader/texture binding
5. **Use drawSimple()** - Skip rotation when not needed

**Expected Performance:**
- 60 FPS @ 1920x1080
- 10,000+ sprites per frame
- <100 draw calls with proper batching

## Dependencies

**LWJGL Modules (version 3.3.3):**
- `lwjgl` - Core LWJGL
- `lwjgl-glfw` - Window management
- `lwjgl-opengl` - OpenGL bindings
- `lwjgl-stb` - STB Image loading

**Add to build.gradle.kts:**
```kotlin
val lwjglVersion = "3.3.3"
val lwjglNatives = "natives-${getOsName()}"

dependencies {
    // LWJGL BOM
    implementation(platform("org.lwjgl:lwjgl-bom:$lwjglVersion"))

    // LWJGL modules
    implementation("org.lwjgl:lwjgl")
    implementation("org.lwjgl:lwjgl-glfw")
    implementation("org.lwjgl:lwjgl-opengl")
    implementation("org.lwjgl:lwjgl-stb")

    // Natives
    runtimeOnly("org.lwjgl:lwjgl::$lwjglNatives")
    runtimeOnly("org.lwjgl:lwjgl-glfw::$lwjglNatives")
    runtimeOnly("org.lwjgl:lwjgl-opengl::$lwjglNatives")
    runtimeOnly("org.lwjgl:lwjgl-stb::$lwjglNatives")
}
```

## Troubleshooting

**"Failed to create GLFW window"**
- Ensure OpenGL 3.3+ support
- Update graphics drivers
- Try different GLFW window hints

**"Shader compilation failed"**
- Check GLSL version (330 core)
- Verify shader syntax
- Check driver support for features used

**Low FPS / Performance issues**
- Check batch flush count (should be low)
- Reduce texture switches
- Use texture atlases
- Profile with `renderer.stats`

**macOS specific:**
- OpenGL support may be limited on newer macOS versions
- Consider using MoltenVK for Vulkan support in the future

## Future Enhancements

- [ ] Font rendering with FreeType or STB TrueType
- [ ] Texture compression (DXT, ETC2)
- [ ] Geometry instancing for massive sprite counts
- [ ] Multiple render targets (framebuffers)
- [ ] Post-processing pipeline
- [ ] Particle system optimization
- [ ] Shader hot-reloading
- [ ] Debug visualization tools

---

**Status:** ✅ Core functionality complete

**Limitations:** Text rendering not yet implemented (requires font atlas generation)

**Tested on:** OpenGL 3.3+ with LWJGL 3.3.3
