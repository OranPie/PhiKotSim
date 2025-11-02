# LWJGL Render System Implementation Plan

**Date:** 2025-11-02
**Version:** 0.6.0 (Planned)
**Target:** Playable prototype with LWJGL rendering

---

## Overview

Implement a complete LWJGL-based rendering system with:
- Backend-agnostic rendering API
- OpenGL 3.3+ core profile
- Efficient batch rendering
- Texture management
- Shader-based rendering
- Integration with existing systems

---

## Architecture

### Layer Structure

```
Application
    ├─ Runtime (input, scene, loop)
    └─ Render
        ├─ render.api (abstraction)
        │   ├─ Renderer interface
        │   ├─ Texture interface
        │   ├─ Shader interface
        │   ├─ RenderBatch interface
        │   └─ RenderContext interface
        │
        └─ render.lwjgl (implementation)
            ├─ LWJGLRenderer
            ├─ LWJGLTexture
            ├─ LWJGLShader
            ├─ LWJGLBatch
            ├─ GLContext
            └─ Renderers
                ├─ NoteRenderer
                ├─ JudgeLineRenderer
                ├─ HitEffectRenderer
                ├─ ParticleRenderer
                └─ UIRenderer
```

---

## Phase 1: Rendering API Abstraction

### 1.1 Core Interfaces

**File:** `src/render/api/Renderer.kt`

```kotlin
package render.api

import core.chart.*
import core.resource.animation.HitEffectInstance
import core.resource.animation.ParticleBurst

/**
 * Backend-agnostic renderer interface
 * Implementations: LWJGL, JavaFX, Android Canvas, etc.
 */
interface Renderer {
    /**
     * Initialize the renderer
     * @param width Window width in pixels
     * @param height Window height in pixels
     */
    fun initialize(width: Int, height: Int)

    /**
     * Begin a new frame
     * Clears buffers and prepares for rendering
     */
    fun beginFrame()

    /**
     * End the current frame
     * Flips buffers and presents the frame
     */
    fun endFrame()

    /**
     * Resize the viewport
     */
    fun resize(width: Int, height: Int)

    /**
     * Get render context for resource management
     */
    fun getContext(): RenderContext

    /**
     * Clean up all resources
     */
    fun dispose()
}

/**
 * Render context for managing textures and shaders
 */
interface RenderContext {
    /**
     * Load texture from byte array
     */
    fun loadTexture(data: ByteArray, name: String): Texture

    /**
     * Load texture from file
     */
    fun loadTextureFromFile(path: String, name: String): Texture

    /**
     * Get loaded texture by name
     */
    fun getTexture(name: String): Texture?

    /**
     * Unload texture
     */
    fun unloadTexture(name: String)

    /**
     * Create shader program
     */
    fun createShader(vertexSource: String, fragmentSource: String): Shader

    /**
     * Get current projection matrix (for UI)
     */
    fun getProjectionMatrix(): FloatArray
}

/**
 * Texture handle
 */
interface Texture {
    val width: Int
    val height: Int
    val id: Any  // Backend-specific (Int for OpenGL, Image for JavaFX)

    fun bind()
    fun unbind()
    fun dispose()
}

/**
 * Shader program
 */
interface Shader {
    fun bind()
    fun unbind()
    fun setUniform(name: String, value: Any)
    fun dispose()
}
```

---

### 1.2 Specialized Renderers

**File:** `src/render/api/GameRenderer.kt`

```kotlin
package render.api

import core.chart.*
import core.resource.animation.*

/**
 * High-level game renderer
 * Uses Renderer for actual drawing
 */
interface GameRenderer {
    /**
     * Render a note
     */
    fun renderNote(
        note: Note,
        renderInfo: NoteRenderInfo,
        texture: Texture,
        isHighlighted: Boolean = false
    )

    /**
     * Render a hold note (head, body, tail)
     */
    fun renderHoldNote(
        note: Note,
        headInfo: NoteRenderInfo,
        tailInfo: NoteRenderInfo,
        headTexture: Texture,
        bodyTexture: Texture,
        tailTexture: Texture
    )

    /**
     * Render a judge line
     */
    fun renderJudgeLine(
        state: JudgeLine.State,
        texture: Texture
    )

    /**
     * Render a hit effect
     */
    fun renderHitEffect(
        effect: HitEffectInstance,
        atlas: Texture,
        config: HitEffectConfig
    )

    /**
     * Render a particle
     */
    fun renderParticle(
        particle: Particle,
        texture: Texture
    )

    /**
     * Render text (for combo, score, etc.)
     */
    fun renderText(
        text: String,
        x: Float,
        y: Float,
        size: Float,
        color: Int
    )
}
```

---

## Phase 2: LWJGL Implementation

### 2.1 Dependencies

**File:** `build.gradle.kts`

```kotlin
dependencies {
    // LWJGL 3.x
    val lwjglVersion = "3.3.3"
    val lwjglNatives = "natives-windows" // or natives-linux, natives-macos

    implementation(platform("org.lwjgl:lwjgl-bom:$lwjglVersion"))

    // Core LWJGL modules
    implementation("org.lwjgl:lwjgl")
    implementation("org.lwjgl:lwjgl-glfw")
    implementation("org.lwjgl:lwjgl-opengl")
    implementation("org.lwjgl:lwjgl-stb")  // For image loading

    // Natives
    runtimeOnly("org.lwjgl:lwjgl::$lwjglNatives")
    runtimeOnly("org.lwjgl:lwjgl-glfw::$lwjglNatives")
    runtimeOnly("org.lwjgl:lwjgl-opengl::$lwjglNatives")
    runtimeOnly("org.lwjgl:lwjgl-stb::$lwjglNatives")
}
```

---

### 2.2 OpenGL Context Setup

**File:** `src/render/lwjgl/GLContext.kt`

```kotlin
package render.lwjgl

import org.lwjgl.glfw.GLFW.*
import org.lwjgl.glfw.GLFWErrorCallback
import org.lwjgl.opengl.GL
import org.lwjgl.opengl.GL33.*
import org.lwjgl.system.MemoryUtil.NULL

/**
 * OpenGL context manager using GLFW
 */
class GLContext(
    private val width: Int,
    private val height: Int,
    private val title: String = "PhiKotSim"
) {
    private var window: Long = NULL

    fun initialize() {
        // Setup error callback
        GLFWErrorCallback.createPrint(System.err).set()

        // Initialize GLFW
        check(glfwInit()) { "Failed to initialize GLFW" }

        // Configure GLFW
        glfwDefaultWindowHints()
        glfwWindowHint(GLFW_CONTEXT_VERSION_MAJOR, 3)
        glfwWindowHint(GLFW_CONTEXT_VERSION_MINOR, 3)
        glfwWindowHint(GLFW_OPENGL_PROFILE, GLFW_OPENGL_CORE_PROFILE)
        glfwWindowHint(GLFW_OPENGL_FORWARD_COMPAT, GLFW_TRUE)
        glfwWindowHint(GLFW_VISIBLE, GLFW_FALSE)
        glfwWindowHint(GLFW_RESIZABLE, GLFW_TRUE)

        // Create window
        window = glfwCreateWindow(width, height, title, NULL, NULL)
        check(window != NULL) { "Failed to create GLFW window" }

        // Make OpenGL context current
        glfwMakeContextCurrent(window)

        // Enable v-sync
        glfwSwapInterval(1)

        // Create OpenGL capabilities
        GL.createCapabilities()

        // Enable blending for transparency
        glEnable(GL_BLEND)
        glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA)

        // Show window
        glfwShowWindow(window)
    }

    fun shouldClose(): Boolean = glfwWindowShouldClose(window)

    fun pollEvents() = glfwPollEvents()

    fun swapBuffers() = glfwSwapBuffers(window)

    fun getWindow(): Long = window

    fun destroy() {
        glfwDestroyWindow(window)
        glfwTerminate()
        glfwSetErrorCallback(null)?.free()
    }
}
```

---

### 2.3 Shader System

**File:** `src/render/lwjgl/LWJGLShader.kt`

```kotlin
package render.lwjgl

import org.lwjgl.opengl.GL33.*
import render.api.Shader

class LWJGLShader(
    vertexSource: String,
    fragmentSource: String
) : Shader {
    private val programId: Int
    private val uniformLocations = mutableMapOf<String, Int>()

    init {
        // Compile vertex shader
        val vertexShader = glCreateShader(GL_VERTEX_SHADER)
        glShaderSource(vertexShader, vertexSource)
        glCompileShader(vertexShader)
        checkShaderCompile(vertexShader, "VERTEX")

        // Compile fragment shader
        val fragmentShader = glCreateShader(GL_FRAGMENT_SHADER)
        glShaderSource(fragmentShader, fragmentSource)
        glCompileShader(fragmentShader)
        checkShaderCompile(fragmentShader, "FRAGMENT")

        // Link program
        programId = glCreateProgram()
        glAttachShader(programId, vertexShader)
        glAttachShader(programId, fragmentShader)
        glLinkProgram(programId)
        checkProgramLink(programId)

        // Clean up shaders
        glDeleteShader(vertexShader)
        glDeleteShader(fragmentShader)
    }

    override fun bind() {
        glUseProgram(programId)
    }

    override fun unbind() {
        glUseProgram(0)
    }

    override fun setUniform(name: String, value: Any) {
        val location = getUniformLocation(name)
        when (value) {
            is Int -> glUniform1i(location, value)
            is Float -> glUniform1f(location, value)
            is FloatArray -> when (value.size) {
                2 -> glUniform2fv(location, value)
                3 -> glUniform3fv(location, value)
                4 -> glUniform4fv(location, value)
                16 -> glUniformMatrix4fv(location, false, value)
                else -> error("Unsupported uniform array size: ${value.size}")
            }
            else -> error("Unsupported uniform type: ${value::class}")
        }
    }

    private fun getUniformLocation(name: String): Int {
        return uniformLocations.getOrPut(name) {
            glGetUniformLocation(programId, name)
        }
    }

    override fun dispose() {
        glDeleteProgram(programId)
    }

    private fun checkShaderCompile(shader: Int, type: String) {
        if (glGetShaderi(shader, GL_COMPILE_STATUS) == GL_FALSE) {
            val log = glGetShaderInfoLog(shader)
            error("$type shader compilation failed:\n$log")
        }
    }

    private fun checkProgramLink(program: Int) {
        if (glGetProgrami(program, GL_LINK_STATUS) == GL_FALSE) {
            val log = glGetProgramInfoLog(program)
            error("Shader program linking failed:\n$log")
        }
    }
}
```

**Default Shaders:**

**File:** `src/render/lwjgl/shaders/sprite.vert`

```glsl
#version 330 core

layout (location = 0) in vec2 aPosition;
layout (location = 1) in vec2 aTexCoord;
layout (location = 2) in vec4 aColor;

out vec2 vTexCoord;
out vec4 vColor;

uniform mat4 uProjection;

void main() {
    gl_Position = uProjection * vec4(aPosition, 0.0, 1.0);
    vTexCoord = aTexCoord;
    vColor = aColor;
}
```

**File:** `src/render/lwjgl/shaders/sprite.frag`

```glsl
#version 330 core

in vec2 vTexCoord;
in vec4 vColor;

out vec4 FragColor;

uniform sampler2D uTexture;

void main() {
    vec4 texColor = texture(uTexture, vTexCoord);
    FragColor = texColor * vColor;
}
```

---

### 2.4 Batch Rendering System

**File:** `src/render/lwjgl/SpriteBatch.kt`

```kotlin
package render.lwjgl

import org.lwjgl.opengl.GL33.*
import org.lwjgl.system.MemoryUtil
import render.api.Texture
import java.nio.FloatBuffer
import kotlin.math.cos
import kotlin.math.sin

/**
 * Efficient batch renderer for sprites
 * Minimizes draw calls by batching quads
 */
class SpriteBatch(
    private val maxSprites: Int = 10000
) {
    private val maxVertices = maxSprites * 4  // 4 vertices per sprite
    private val maxIndices = maxSprites * 6   // 6 indices per sprite (2 triangles)

    private val vertexSize = 8  // position(2) + texCoord(2) + color(4)
    private val vertexSizeBytes = vertexSize * Float.SIZE_BYTES

    private var vao: Int = 0
    private var vbo: Int = 0
    private var ebo: Int = 0

    private lateinit var vertexBuffer: FloatBuffer
    private var spriteCount = 0
    private var currentTexture: Texture? = null

    init {
        initialize()
    }

    private fun initialize() {
        // Create VAO
        vao = glGenVertexArrays()
        glBindVertexArray(vao)

        // Create VBO
        vbo = glGenBuffers()
        glBindBuffer(GL_ARRAY_BUFFER, vbo)
        glBufferData(GL_ARRAY_BUFFER, (maxVertices * vertexSizeBytes).toLong(), GL_DYNAMIC_DRAW)

        // Position attribute
        glEnableVertexAttribArray(0)
        glVertexAttribPointer(0, 2, GL_FLOAT, false, vertexSizeBytes, 0)

        // TexCoord attribute
        glEnableVertexAttribArray(1)
        glVertexAttribPointer(1, 2, GL_FLOAT, false, vertexSizeBytes, (2 * Float.SIZE_BYTES).toLong())

        // Color attribute
        glEnableVertexAttribArray(2)
        glVertexAttribPointer(2, 4, GL_FLOAT, false, vertexSizeBytes, (4 * Float.SIZE_BYTES).toLong())

        // Create EBO (static indices)
        ebo = glGenBuffers()
        glBindBuffer(GL_ELEMENT_ARRAY_BUFFER, ebo)

        val indices = IntArray(maxIndices) { i ->
            val quad = i / 6
            val offset = quad * 4
            when (i % 6) {
                0 -> offset + 0
                1 -> offset + 1
                2 -> offset + 2
                3 -> offset + 2
                4 -> offset + 3
                5 -> offset + 0
                else -> 0
            }
        }
        glBufferData(GL_ELEMENT_ARRAY_BUFFER, indices, GL_STATIC_DRAW)

        // Create vertex buffer
        vertexBuffer = MemoryUtil.memAllocFloat(maxVertices * vertexSize)

        // Unbind
        glBindVertexArray(0)
    }

    fun begin() {
        spriteCount = 0
        vertexBuffer.clear()
    }

    fun draw(
        texture: Texture,
        x: Float, y: Float,
        width: Float, height: Float,
        rotation: Float = 0f,
        originX: Float = 0.5f,
        originY: Float = 0.5f,
        color: Int = 0xFFFFFFFF.toInt(),
        u0: Float = 0f, v0: Float = 0f,
        u1: Float = 1f, v1: Float = 1f
    ) {
        // Check if we need to flush
        if (texture != currentTexture || spriteCount >= maxSprites) {
            flush()
            currentTexture = texture
        }

        // Extract color components (ARGB)
        val a = ((color shr 24) and 0xFF) / 255f
        val r = ((color shr 16) and 0xFF) / 255f
        val g = ((color shr 8) and 0xFF) / 255f
        val b = (color and 0xFF) / 255f

        // Calculate vertices
        val ox = width * originX
        val oy = height * originY

        val cos = cos(Math.toRadians(rotation.toDouble())).toFloat()
        val sin = sin(Math.toRadians(rotation.toDouble())).toFloat()

        fun rotate(px: Float, py: Float): Pair<Float, Float> {
            val rx = px - ox
            val ry = py - oy
            return Pair(
                x + rx * cos - ry * sin + ox,
                y + rx * sin + ry * cos + oy
            )
        }

        val (x1, y1) = rotate(0f, 0f)
        val (x2, y2) = rotate(width, 0f)
        val (x3, y3) = rotate(width, height)
        val (x4, y4) = rotate(0f, height)

        // Add vertices to buffer
        // Vertex 1 (bottom-left)
        vertexBuffer.put(x1).put(y1).put(u0).put(v1).put(r).put(g).put(b).put(a)

        // Vertex 2 (bottom-right)
        vertexBuffer.put(x2).put(y2).put(u1).put(v1).put(r).put(g).put(b).put(a)

        // Vertex 3 (top-right)
        vertexBuffer.put(x3).put(y3).put(u1).put(v0).put(r).put(g).put(b).put(a)

        // Vertex 4 (top-left)
        vertexBuffer.put(x4).put(y4).put(u0).put(v0).put(r).put(g).put(b).put(a)

        spriteCount++
    }

    fun end() {
        flush()
    }

    private fun flush() {
        if (spriteCount == 0) return

        vertexBuffer.flip()

        // Bind texture
        currentTexture?.bind()

        // Upload vertex data
        glBindBuffer(GL_ARRAY_BUFFER, vbo)
        glBufferSubData(GL_ARRAY_BUFFER, 0, vertexBuffer)

        // Draw
        glBindVertexArray(vao)
        glDrawElements(GL_TRIANGLES, spriteCount * 6, GL_UNSIGNED_INT, 0)

        // Reset
        vertexBuffer.clear()
        spriteCount = 0
    }

    fun dispose() {
        MemoryUtil.memFree(vertexBuffer)
        glDeleteBuffers(vbo)
        glDeleteBuffers(ebo)
        glDeleteVertexArrays(vao)
    }
}
```

---

### 2.5 Texture Management

**File:** `src/render/lwjgl/LWJGLTexture.kt`

```kotlin
package render.lwjgl

import org.lwjgl.opengl.GL33.*
import org.lwjgl.stb.STBImage.*
import org.lwjgl.system.MemoryStack
import render.api.Texture
import java.nio.ByteBuffer

class LWJGLTexture private constructor(
    override val id: Any,  // Int (OpenGL texture ID)
    override val width: Int,
    override val height: Int
) : Texture {

    private val textureId: Int = id as Int

    override fun bind() {
        glBindTexture(GL_TEXTURE_2D, textureId)
    }

    override fun unbind() {
        glBindTexture(GL_TEXTURE_2D, 0)
    }

    override fun dispose() {
        glDeleteTextures(textureId)
    }

    companion object {
        fun fromByteArray(data: ByteArray): LWJGLTexture {
            val buffer = ByteBuffer.allocateDirect(data.size)
            buffer.put(data)
            buffer.flip()

            MemoryStack.stackPush().use { stack ->
                val w = stack.mallocInt(1)
                val h = stack.mallocInt(1)
                val channels = stack.mallocInt(1)

                stbi_set_flip_vertically_on_load(true)
                val image = stbi_load_from_memory(buffer, w, h, channels, 4)
                    ?: error("Failed to load texture: ${stbi_failure_reason()}")

                val width = w.get()
                val height = h.get()

                val textureId = glGenTextures()
                glBindTexture(GL_TEXTURE_2D, textureId)

                // Upload texture data
                glTexImage2D(
                    GL_TEXTURE_2D, 0, GL_RGBA,
                    width, height, 0,
                    GL_RGBA, GL_UNSIGNED_BYTE, image
                )

                // Set texture parameters
                glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_LINEAR)
                glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_LINEAR)
                glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, GL_CLAMP_TO_EDGE)
                glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, GL_CLAMP_TO_EDGE)

                // Generate mipmaps
                glGenerateMipmap(GL_TEXTURE_2D)

                stbi_image_free(image)

                return LWJGLTexture(textureId, width, height)
            }
        }

        fun fromFile(path: String): LWJGLTexture {
            MemoryStack.stackPush().use { stack ->
                val w = stack.mallocInt(1)
                val h = stack.mallocInt(1)
                val channels = stack.mallocInt(1)

                stbi_set_flip_vertically_on_load(true)
                val image = stbi_load(path, w, h, channels, 4)
                    ?: error("Failed to load texture from $path: ${stbi_failure_reason()}")

                val width = w.get()
                val height = h.get()

                val textureId = glGenTextures()
                glBindTexture(GL_TEXTURE_2D, textureId)

                glTexImage2D(
                    GL_TEXTURE_2D, 0, GL_RGBA,
                    width, height, 0,
                    GL_RGBA, GL_UNSIGNED_BYTE, image
                )

                glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_LINEAR)
                glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_LINEAR)
                glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, GL_CLAMP_TO_EDGE)
                glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, GL_CLAMP_TO_EDGE)

                glGenerateMipmap(GL_TEXTURE_2D)

                stbi_image_free(image)

                return LWJGLTexture(textureId, width, height)
            }
        }
    }
}
```

---

## Phase 3: Game Renderers

### 3.1 Note Renderer

**File:** `src/render/lwjgl/renderers/NoteRenderer.kt`

```kotlin
package render.lwjgl.renderers

import core.chart.*
import render.api.Texture
import render.lwjgl.SpriteBatch

class NoteRenderer(
    private val batch: SpriteBatch,
    private val screenWidth: Int,
    private val screenHeight: Int
) {
    fun renderNote(
        note: Note,
        renderInfo: NoteRenderInfo,
        texture: Texture
    ) {
        // Convert normalized position to screen coordinates
        val screenX = (renderInfo.position.x * screenWidth).toFloat()
        val screenY = (renderInfo.position.y * screenHeight).toFloat()

        // Calculate size
        val size = (renderInfo.size * 120).toFloat()  // Base size 120px

        // Calculate color with alpha
        val alpha = renderInfo.alpha
        val color = (alpha shl 24) or 0xFFFFFF

        batch.draw(
            texture = texture,
            x = screenX,
            y = screenY,
            width = size,
            height = size,
            rotation = 0f,
            originX = 0.5f,
            originY = 0.5f,
            color = color
        )
    }

    fun renderHoldNote(
        note: Note,
        headInfo: NoteRenderInfo,
        tailInfo: NoteRenderInfo,
        headTexture: Texture,
        bodyTexture: Texture,
        tailTexture: Texture
    ) {
        // Render head
        renderNote(note, headInfo, headTexture)

        // Render body (stretched between head and tail)
        val headX = (headInfo.position.x * screenWidth).toFloat()
        val headY = (headInfo.position.y * screenHeight).toFloat()
        val tailX = (tailInfo.position.x * screenWidth).toFloat()
        val tailY = (tailInfo.position.y * screenHeight).toFloat()

        val dx = tailX - headX
        val dy = tailY - headY
        val length = kotlin.math.sqrt(dx * dx + dy * dy)
        val angle = Math.toDegrees(kotlin.math.atan2(dy.toDouble(), dx.toDouble())).toFloat()

        val bodyWidth = 60f  // Width of hold body
        batch.draw(
            texture = bodyTexture,
            x = headX,
            y = headY,
            width = length,
            height = bodyWidth,
            rotation = angle,
            originX = 0f,
            originY = 0.5f,
            color = 0xFFFFFFFF.toInt()
        )

        // Render tail
        renderNote(note.copy(startTime = note.endTime), tailInfo, tailTexture)
    }
}
```

---

### 3.2 Judge Line Renderer

**File:** `src/render/lwjgl/renderers/JudgeLineRenderer.kt`

```kotlin
package render.lwjgl.renderers

import core.chart.JudgeLine
import render.api.Texture
import render.lwjgl.SpriteBatch

class JudgeLineRenderer(
    private val batch: SpriteBatch,
    private val screenWidth: Int,
    private val screenHeight: Int
) {
    fun renderJudgeLine(
        state: JudgeLine.State,
        texture: Texture
    ) {
        val x = (state.centerX * screenWidth).toFloat()
        val y = (state.centerY * screenHeight).toFloat()

        val width = screenWidth.toFloat()  // Full screen width
        val height = 10f  // Line thickness

        val alpha = (state.alpha * 255).toInt()
        val color = (alpha shl 24) or 0xFFFFFF

        batch.draw(
            texture = texture,
            x = x,
            y = y,
            width = width,
            height = height,
            rotation = state.rotation.toFloat(),
            originX = state.anchor.x.toFloat(),
            originY = state.anchor.y.toFloat(),
            color = color
        )
    }
}
```

---

### 3.3 Hit Effect Renderer

**File:** `src/render/lwjgl/renderers/HitEffectRendererImpl.kt`

```kotlin
package render.lwjgl.renderers

import core.resource.animation.*
import render.api.Texture
import render.lwjgl.SpriteBatch

class HitEffectRendererImpl(
    private val batch: SpriteBatch,
    private val screenWidth: Int,
    private val screenHeight: Int
) : HitEffectRenderer {

    override fun renderFrame(
        frameIndex: Int,
        x: Double,
        y: Double,
        rotation: Double,
        scale: Double,
        tintColor: RGBA?
    ) {
        // Implemented by HitEffectManager when calling render
        // This is a callback interface
    }

    override fun renderParticle(
        x: Double,
        y: Double,
        size: Double,
        color: RGBA
    ) {
        // Implemented by ParticleManager
    }

    fun renderHitEffect(
        effect: HitEffectInstance,
        atlas: Texture,
        config: HitEffectConfig
    ) {
        val frameIndex = effect.currentFrame
        val gridX = config.gridX
        val gridY = config.gridY

        // Calculate UV coordinates for this frame
        val frameX = frameIndex % gridX
        val frameY = frameIndex / gridX

        val u0 = frameX.toFloat() / gridX
        val v0 = frameY.toFloat() / gridY
        val u1 = (frameX + 1).toFloat() / gridX
        val v1 = (frameY + 1).toFloat() / gridY

        // Convert position to screen coordinates
        val screenX = (effect.x * screenWidth).toFloat()
        val screenY = (effect.y * screenHeight).toFloat()

        val size = (config.scale * 200).toFloat()

        val color = effect.tintColor?.toARGB() ?: 0xFFFFFFFF.toInt()

        batch.draw(
            texture = atlas,
            x = screenX,
            y = screenY,
            width = size,
            height = size,
            rotation = effect.angleDeg.toFloat(),
            originX = 0.5f,
            originY = 0.5f,
            color = color,
            u0 = u0, v0 = v0,
            u1 = u1, v1 = v1
        )
    }
}
```

---

## Phase 4: Integration

### 4.1 Main Renderer

**File:** `src/render/lwjgl/LWJGLRenderer.kt`

```kotlin
package render.lwjgl

import core.chart.*
import core.resource.ResourcePack
import core.resource.animation.*
import render.api.*
import render.lwjgl.renderers.*

class LWJGLRenderer(
    private val width: Int,
    private val height: Int
) : Renderer {

    private lateinit var glContext: GLContext
    private lateinit var shader: LWJGLShader
    private lateinit var batch: SpriteBatch
    private lateinit var context: LWJGLRenderContext

    private lateinit var noteRenderer: NoteRenderer
    private lateinit var judgeLineRenderer: JudgeLineRenderer
    private lateinit var hitEffectRenderer: HitEffectRendererImpl

    override fun initialize(width: Int, height: Int) {
        // Initialize OpenGL context
        glContext = GLContext(width, height)
        glContext.initialize()

        // Create shader
        shader = LWJGLShader(
            vertexSource = loadShader("sprite.vert"),
            fragmentSource = loadShader("sprite.frag")
        )

        // Create batch
        batch = SpriteBatch()

        // Create context
        context = LWJGLRenderContext()

        // Create renderers
        noteRenderer = NoteRenderer(batch, width, height)
        judgeLineRenderer = JudgeLineRenderer(batch, width, height)
        hitEffectRenderer = HitEffectRendererImpl(batch, width, height)

        // Setup projection matrix (orthographic)
        val projection = createOrthographicMatrix(0f, width.toFloat(), 0f, height.toFloat())
        shader.bind()
        shader.setUniform("uProjection", projection)
        shader.setUniform("uTexture", 0)
        shader.unbind()
    }

    override fun beginFrame() {
        glClear(GL_COLOR_BUFFER_BIT)
        glClearColor(0.0f, 0.0f, 0.0f, 1.0f)

        shader.bind()
        batch.begin()
    }

    override fun endFrame() {
        batch.end()
        shader.unbind()

        glContext.swapBuffers()
        glContext.pollEvents()
    }

    override fun resize(width: Int, height: Int) {
        glViewport(0, 0, width, height)

        val projection = createOrthographicMatrix(0f, width.toFloat(), 0f, height.toFloat())
        shader.bind()
        shader.setUniform("uProjection", projection)
        shader.unbind()
    }

    override fun getContext(): RenderContext = context

    override fun dispose() {
        batch.dispose()
        shader.dispose()
        glContext.destroy()
    }

    // Helper: Create orthographic projection matrix
    private fun createOrthographicMatrix(
        left: Float, right: Float,
        bottom: Float, top: Float
    ): FloatArray {
        val matrix = FloatArray(16)
        matrix[0] = 2f / (right - left)
        matrix[5] = 2f / (top - bottom)
        matrix[10] = -1f
        matrix[12] = -(right + left) / (right - left)
        matrix[13] = -(top + bottom) / (top - bottom)
        matrix[15] = 1f
        return matrix
    }

    // Helper: Load shader from resources
    private fun loadShader(name: String): String {
        return this::class.java.getResource("/shaders/$name")?.readText()
            ?: error("Shader not found: $name")
    }
}
```

---

## Phase 5: Testing & Optimization

### 5.1 Performance Targets

- **60 FPS** at 1920x1080
- **< 16.67ms** frame time
- **< 100** draw calls per frame (via batching)
- **< 500MB** VRAM usage

### 5.2 Optimization Techniques

1. **Batch Rendering** ✅ Already implemented
2. **Texture Atlasing** - Combine small textures
3. **Culling** - Don't render off-screen objects
4. **Object Pooling** - Reuse vertex buffers
5. **Level of Detail** - Reduce quality for distant objects

---

## Implementation Timeline

### Week 1: Foundation
- [x] Setup LWJGL dependencies
- [ ] Implement GLContext
- [ ] Implement LWJGLShader
- [ ] Implement LWJGLTexture
- [ ] Write and test basic shaders

### Week 2: Batch System
- [ ] Implement SpriteBatch
- [ ] Test batch rendering performance
- [ ] Optimize vertex buffer management

### Week 3: Game Renderers
- [ ] Implement NoteRenderer
- [ ] Implement JudgeLineRenderer
- [ ] Implement HitEffectRenderer
- [ ] Implement ParticleRenderer

### Week 4: Integration & Testing
- [ ] Integrate with ResourcePack system
- [ ] Integrate with Chart system
- [ ] Integrate with Animation system
- [ ] Performance testing and optimization

---

## File Structure

```
src/
├─ render/
│   ├─ api/
│   │   ├─ Renderer.kt
│   │   ├─ Texture.kt
│   │   ├─ Shader.kt
│   │   └─ GameRenderer.kt
│   │
│   └─ lwjgl/
│       ├─ GLContext.kt
│       ├─ LWJGLRenderer.kt
│       ├─ LWJGLShader.kt
│       ├─ LWJGLTexture.kt
│       ├─ LWJGLRenderContext.kt
│       ├─ SpriteBatch.kt
│       │
│       ├─ renderers/
│       │   ├─ NoteRenderer.kt
│       │   ├─ JudgeLineRenderer.kt
│       │   ├─ HitEffectRendererImpl.kt
│       │   ├─ ParticleRenderer.kt
│       │   └─ UIRenderer.kt
│       │
│       └─ shaders/
│           ├─ sprite.vert
│           ├─ sprite.frag
│           ├─ particle.vert
│           └─ particle.frag

resources/
└─ shaders/
    ├─ sprite.vert
    ├─ sprite.frag
    ├─ particle.vert
    └─ particle.frag
```

---

## Success Criteria

✅ **Working prototype** that can:
1. Load and display a chart
2. Render notes moving along judge lines
3. Render hit effects on input
4. Maintain 60 FPS at 1080p
5. Support resource pack textures

---

## Next Steps

After LWJGL renderer is complete:
1. Implement runtime system (input, game loop)
2. Integrate all systems (judge, timing, audio, render)
3. Create playable demo
4. Performance optimization
5. Add UI overlays (combo, score, pause menu)

---

**Status:** 📋 Planning Complete
**Ready to Start:** Week 1 - Foundation
**Estimated Completion:** 4 weeks
