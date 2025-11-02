package render.lwjgl

import org.lwjgl.stb.STBTTFontinfo
import org.lwjgl.stb.STBTruetype.*
import org.lwjgl.system.MemoryStack
import org.lwjgl.system.MemoryUtil
import java.nio.ByteBuffer
import kotlin.math.ceil

/**
 * Font atlas generator using STB TrueType
 *
 * Generates a texture atlas containing ASCII characters (32-126)
 * Supports rendering text with proper glyph metrics
 */
class FontAtlas(
    private val fontData: ByteBuffer,
    val fontSize: Float
) {
    private val fontInfo = STBTTFontinfo.create()
    private val glyphData = mutableMapOf<Char, GlyphData>()

    val atlasWidth: Int
    val atlasHeight: Int
    val atlasTexture: GLTexture

    private val scale: Float
    private var ascent: Int = 0
    private var descent: Int = 0
    private var lineGap: Int = 0

    /**
     * Get ascent (distance from baseline to top of line)
     */
    fun getAscent(): Float = ascent.toFloat()

    /**
     * Get descent (distance from baseline to bottom of line)
     */
    fun getDescent(): Float = descent.toFloat()

    init {
        // Ensure buffer is positioned at start
        fontData.rewind()

        // Initialize font
        if (!stbtt_InitFont(fontInfo, fontData)) {
            val remaining = fontData.remaining()
            throw RuntimeException("Failed to initialize font (buffer size: $remaining bytes)")
        }

        // Calculate scale for pixel height
        scale = stbtt_ScaleForPixelHeight(fontInfo, fontSize)

        // Get font metrics
        MemoryStack.stackPush().use { stack ->
            val pAscent = stack.mallocInt(1)
            val pDescent = stack.mallocInt(1)
            val pLineGap = stack.mallocInt(1)

            stbtt_GetFontVMetrics(fontInfo, pAscent, pDescent, pLineGap)

            ascent = (pAscent.get(0) * scale).toInt()
            descent = (pDescent.get(0) * scale).toInt()
            lineGap = (pLineGap.get(0) * scale).toInt()
        }

        // Generate atlas with extended character support
        // Include: ASCII (32-126), CJK common characters (0x4E00-0x9FFF)
        val charRanges = listOf(
            32..126,           // Basic Latin (ASCII printable)
            0x4E00..0x9FFF     // CJK Unified Ideographs (Common Chinese/Japanese/Korean)
        )

        // Filter to only include glyphs that exist in the font
        val chars = charRanges.flatMap { range ->
            range.mapNotNull { codepoint ->
                val ch = codepoint.toChar()
                // Check if glyph exists in font
                val glyphIndex = stbtt_FindGlyphIndex(fontInfo, codepoint)
                if (glyphIndex != 0) ch else null
            }
        }

        println("FontAtlas: Loading ${chars.size} glyphs (including CJK characters)")

        // Calculate atlas dimensions
        val padding = 2
        var currentX = padding
        var currentY = padding
        var maxRowHeight = 0

        // Start with larger atlas size for CJK support
        // Dynamically adjust based on number of glyphs
        var atlasW = when {
            chars.size > 10000 -> 4096  // Large CJK set
            chars.size > 1000 -> 2048   // Medium set
            chars.size > 500 -> 1024    // Small set
            else -> 512                  // ASCII only
        }

        // First pass: calculate required dimensions
        chars.forEach { ch ->
            MemoryStack.stackPush().use { stack ->
                val x0 = stack.mallocInt(1)
                val y0 = stack.mallocInt(1)
                val x1 = stack.mallocInt(1)
                val y1 = stack.mallocInt(1)

                stbtt_GetCodepointBitmapBox(fontInfo, ch.code, scale, scale, x0, y0, x1, y1)

                val w = x1.get(0) - x0.get(0)
                val h = y1.get(0) - y0.get(0)

                if (currentX + w + padding > atlasW) {
                    currentX = padding
                    currentY += maxRowHeight + padding
                    maxRowHeight = 0
                }

                currentX += w + padding
                maxRowHeight = maxOf(maxRowHeight, h)
            }
        }

        atlasWidth = atlasW
        atlasHeight = currentY + maxRowHeight + padding

        println("FontAtlas: Atlas size = ${atlasWidth}x${atlasHeight}")

        // Create atlas bitmap
        val bitmap = MemoryUtil.memAlloc(atlasWidth * atlasHeight)
        bitmap.put(ByteArray(atlasWidth * atlasHeight) { 0 })
        bitmap.flip()

        // Second pass: bake glyphs into atlas
        currentX = padding
        currentY = padding
        maxRowHeight = 0

        chars.forEach { ch ->
            MemoryStack.stackPush().use { stack ->
                val advanceWidth = stack.mallocInt(1)
                val leftSideBearing = stack.mallocInt(1)

                stbtt_GetCodepointHMetrics(fontInfo, ch.code, advanceWidth, leftSideBearing)

                val x0 = stack.mallocInt(1)
                val y0 = stack.mallocInt(1)
                val x1 = stack.mallocInt(1)
                val y1 = stack.mallocInt(1)

                stbtt_GetCodepointBitmapBox(fontInfo, ch.code, scale, scale, x0, y0, x1, y1)

                val w = x1.get(0) - x0.get(0)
                val h = y1.get(0) - y0.get(0)

                if (currentX + w + padding > atlasWidth) {
                    currentX = padding
                    currentY += maxRowHeight + padding
                    maxRowHeight = 0
                }

                // Render glyph to bitmap
                stbtt_MakeCodepointBitmap(
                    fontInfo,
                    bitmap,
                    w, h,
                    atlasWidth,
                    scale, scale,
                    ch.code
                )

                // Copy to atlas at current position
                for (row in 0 until h) {
                    val srcOffset = row * atlasWidth
                    val dstOffset = (currentY + row) * atlasWidth + currentX

                    for (col in 0 until w) {
                        bitmap.put(dstOffset + col, bitmap.get(srcOffset + col))
                    }
                }

                // Store glyph data
                glyphData[ch] = GlyphData(
                    x = currentX,
                    y = currentY,
                    width = w,
                    height = h,
                    xOffset = x0.get(0),
                    yOffset = y0.get(0),
                    xAdvance = (advanceWidth.get(0) * scale).toInt()
                )

                currentX += w + padding
                maxRowHeight = maxOf(maxRowHeight, h)
            }
        }

        // Create OpenGL texture from bitmap
        atlasTexture = GLTexture.createEmpty(
            atlasWidth,
            atlasHeight,
            format = org.lwjgl.opengl.GL30.GL_RED,
            type = org.lwjgl.opengl.GL11.GL_UNSIGNED_BYTE
        )

        atlasTexture.bind()
        org.lwjgl.opengl.GL11.glTexImage2D(
            org.lwjgl.opengl.GL11.GL_TEXTURE_2D,
            0,
            org.lwjgl.opengl.GL30.GL_RED,
            atlasWidth,
            atlasHeight,
            0,
            org.lwjgl.opengl.GL30.GL_RED,
            org.lwjgl.opengl.GL11.GL_UNSIGNED_BYTE,
            bitmap
        )
        atlasTexture.unbind()

        // Free bitmap
        MemoryUtil.memFree(bitmap)
    }

    /**
     * Get glyph data for character
     */
    fun getGlyph(ch: Char): GlyphData? = glyphData[ch]

    /**
     * Calculate width of text string
     */
    fun getTextWidth(text: String): Float {
        var width = 0f
        text.forEach { ch ->
            glyphData[ch]?.let { width += it.xAdvance }
        }
        return width
    }

    /**
     * Get line height
     */
    fun getLineHeight(): Float = (ascent - descent + lineGap).toFloat()

    /**
     * Dispose atlas
     */
    fun dispose() {
        atlasTexture.dispose()
        // Free font data buffer
        MemoryUtil.memFree(fontData)
    }

    /**
     * Glyph rendering data
     */
    data class GlyphData(
        val x: Int,           // Position in atlas
        val y: Int,
        val width: Int,       // Glyph dimensions
        val height: Int,
        val xOffset: Int,     // Offset from cursor
        val yOffset: Int,
        val xAdvance: Int     // Cursor advance
    )

    companion object {
        /**
         * Load font from byte array
         */
        fun fromBytes(fontData: ByteArray, fontSize: Float): FontAtlas {
            val buffer = MemoryUtil.memAlloc(fontData.size)
            try {
                buffer.put(fontData)
                buffer.flip()

                // Verify buffer has data
                if (buffer.remaining() == 0) {
                    throw RuntimeException("Font buffer is empty")
                }

                return FontAtlas(buffer, fontSize)
            } catch (e: Exception) {
                // Clean up on error
                MemoryUtil.memFree(buffer)
                throw e
            }
        }

        /**
         * Load font from file
         */
        fun fromFile(path: String, fontSize: Float): FontAtlas {
            val fontData = java.io.File(path).readBytes()
            return fromBytes(fontData, fontSize)
        }
    }
}
