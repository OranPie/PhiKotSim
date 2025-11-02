package render.lwjgl

import org.lwjgl.opengl.GL11.*
import org.lwjgl.opengl.GL20.*
import org.lwjgl.opengl.GL30.*
import org.lwjgl.system.MemoryStack
import render.api.Shader
import java.nio.FloatBuffer

/**
 * OpenGL shader program implementation
 *
 * Wraps OpenGL shader program with uniform management
 * Supports vertex and fragment shaders
 */
class GLShader(
    vertexSource: String,
    fragmentSource: String
) : Shader {

    private val programId: Int
    private val uniformLocations = mutableMapOf<String, Int>()
    private var disposed = false

    init {
        // Compile vertex shader
        val vertexShader = compileShader(GL_VERTEX_SHADER, vertexSource)

        // Compile fragment shader
        val fragmentShader = compileShader(GL_FRAGMENT_SHADER, fragmentSource)

        // Link shader program
        programId = linkProgram(vertexShader, fragmentShader)

        // Clean up individual shaders (no longer needed after linking)
        glDeleteShader(vertexShader)
        glDeleteShader(fragmentShader)
    }

    override fun bind() {
        if (disposed) {
            throw IllegalStateException("Cannot bind disposed shader")
        }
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
            is FloatArray -> {
                when (value.size) {
                    2 -> glUniform2f(location, value[0], value[1])
                    3 -> glUniform3f(location, value[0], value[1], value[2])
                    4 -> glUniform4f(location, value[0], value[1], value[2], value[3])
                    16 -> {
                        // mat4
                        MemoryStack.stackPush().use { stack ->
                            val buffer = stack.mallocFloat(16)
                            buffer.put(value)
                            buffer.flip()
                            glUniformMatrix4fv(location, false, buffer)
                        }
                    }
                    else -> throw IllegalArgumentException("Unsupported float array size: ${value.size}")
                }
            }
            else -> throw IllegalArgumentException("Unsupported uniform type: ${value::class.simpleName}")
        }
    }

    override fun dispose() {
        if (!disposed) {
            glDeleteProgram(programId)
            uniformLocations.clear()
            disposed = true
        }
    }

    /**
     * Get uniform location (cached)
     */
    private fun getUniformLocation(name: String): Int {
        return uniformLocations.getOrPut(name) {
            val location = glGetUniformLocation(programId, name)
            if (location == -1) {
                println("Warning: Uniform '$name' not found in shader")
            }
            location
        }
    }

    /**
     * Get attribute location
     */
    fun getAttribLocation(name: String): Int {
        return glGetAttribLocation(programId, name)
    }

    /**
     * Compile shader from source
     */
    private fun compileShader(type: Int, source: String): Int {
        val shaderId = glCreateShader(type)

        glShaderSource(shaderId, source)
        glCompileShader(shaderId)

        // Check compilation status
        val status = glGetShaderi(shaderId, GL_COMPILE_STATUS)
        if (status == GL_FALSE) {
            val log = glGetShaderInfoLog(shaderId)
            val shaderType = if (type == GL_VERTEX_SHADER) "vertex" else "fragment"
            throw RuntimeException("Failed to compile $shaderType shader:\n$log")
        }

        return shaderId
    }

    /**
     * Link shader program
     */
    private fun linkProgram(vertexShader: Int, fragmentShader: Int): Int {
        val program = glCreateProgram()

        glAttachShader(program, vertexShader)
        glAttachShader(program, fragmentShader)
        glLinkProgram(program)

        // Check link status
        val status = glGetProgrami(program, GL_LINK_STATUS)
        if (status == GL_FALSE) {
            val log = glGetProgramInfoLog(program)
            throw RuntimeException("Failed to link shader program:\n$log")
        }

        // Note: We skip glValidateProgram here because it requires a VAO to be bound
        // and may give false warnings during shader creation.
        // Validation happens automatically during rendering when a VAO is bound.

        return program
    }

    companion object {
        /**
         * Default sprite shader vertex source (GLSL 3.3 Core)
         */
        val DEFAULT_VERTEX_SHADER = """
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
        """.trimIndent()

        /**
         * Default sprite shader fragment source (GLSL 3.3 Core)
         */
        val DEFAULT_FRAGMENT_SHADER = """
            #version 330 core

            in vec2 v_texCoord;
            in vec4 v_color;

            uniform sampler2D u_texture;

            out vec4 fragColor;

            void main() {
                vec4 texColor = texture(u_texture, v_texCoord);
                fragColor = texColor * v_color;
            }
        """.trimIndent()

        /**
         * Text rendering shader vertex source (GLSL 3.3 Core)
         */
        val TEXT_VERTEX_SHADER = """
            #version 330 core

            layout(location = 0) in vec2 a_position;
            layout(location = 1) in vec2 a_texCoord;

            uniform mat4 u_projection;

            out vec2 v_texCoord;

            void main() {
                gl_Position = u_projection * vec4(a_position, 0.0, 1.0);
                v_texCoord = a_texCoord;
            }
        """.trimIndent()

        /**
         * Text rendering shader fragment source (GLSL 3.3 Core)
         */
        val TEXT_FRAGMENT_SHADER = """
            #version 330 core

            in vec2 v_texCoord;

            uniform sampler2D u_texture;
            uniform vec4 u_color;

            out vec4 fragColor;

            void main() {
                float alpha = texture(u_texture, v_texCoord).r;
                fragColor = vec4(u_color.rgb, u_color.a * alpha);
            }
        """.trimIndent()

        /**
         * Create default sprite shader
         */
        fun createDefaultSpriteShader(): GLShader {
            return GLShader(DEFAULT_VERTEX_SHADER, DEFAULT_FRAGMENT_SHADER)
        }

        /**
         * Create text rendering shader
         */
        fun createTextShader(): GLShader {
            return GLShader(TEXT_VERTEX_SHADER, TEXT_FRAGMENT_SHADER)
        }
    }
}
