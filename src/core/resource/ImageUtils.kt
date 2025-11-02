package core.resource

import java.io.ByteArrayInputStream
import javax.imageio.ImageIO
import java.awt.image.BufferedImage
import java.io.ByteArrayOutputStream

/**
 * Image processing utilities for resource loading
 */
object ImageUtils {

    /**
     * Image slice region
     */
    data class SliceRegion(
        val x: Int,
        val y: Int,
        val width: Int,
        val height: Int
    )

    /**
     * Sliced hold note parts
     */
    data class SlicedHoldParts(
        val tail: BufferedImage,
        val body: BufferedImage,
        val head: BufferedImage
    )

    /**
     * Decode image from bytes
     */
    fun decodeImage(bytes: ByteArray): BufferedImage {
        ByteArrayInputStream(bytes).use { input ->
            return ImageIO.read(input)
                ?: throw IllegalArgumentException("Failed to decode image")
        }
    }

    /**
     * Encode image to bytes (PNG format)
     */
    fun encodeImage(image: BufferedImage, format: String = "PNG"): ByteArray {
        ByteArrayOutputStream().use { output ->
            ImageIO.write(image, format, output)
            return output.toByteArray()
        }
    }

    /**
     * Scale image to new dimensions
     */
    fun scaleImage(
        image: BufferedImage,
        scaleX: Double,
        scaleY: Double = scaleX
    ): BufferedImage {
        val newWidth = (image.width * scaleX).toInt().coerceAtLeast(1)
        val newHeight = (image.height * scaleY).toInt().coerceAtLeast(1)

        val scaled = BufferedImage(newWidth, newHeight, BufferedImage.TYPE_INT_ARGB)
        val g = scaled.createGraphics()

        // Use high-quality rendering hints
        g.setRenderingHint(
            java.awt.RenderingHints.KEY_INTERPOLATION,
            java.awt.RenderingHints.VALUE_INTERPOLATION_BICUBIC
        )
        g.setRenderingHint(
            java.awt.RenderingHints.KEY_RENDERING,
            java.awt.RenderingHints.VALUE_RENDER_QUALITY
        )
        g.setRenderingHint(
            java.awt.RenderingHints.KEY_ANTIALIASING,
            java.awt.RenderingHints.VALUE_ANTIALIAS_ON
        )

        g.drawImage(image, 0, 0, newWidth, newHeight, null)
        g.dispose()

        return scaled
    }

    /**
     * Slice image into rectangular region
     */
    fun sliceImage(image: BufferedImage, region: SliceRegion): BufferedImage {
        val x = region.x.coerceIn(0, image.width - 1)
        val y = region.y.coerceIn(0, image.height - 1)
        val w = region.width.coerceIn(1, image.width - x)
        val h = region.height.coerceIn(1, image.height - y)

        return image.getSubimage(x, y, w, h)
    }

    /**
     * Slice hold note atlas into three parts
     *
     * Layout (top to bottom):
     * - Tail (tailHeight pixels)
     * - Body (remaining pixels - headHeight)
     * - Head (headHeight pixels)
     *
     * @param image The hold note atlas image
     * @param tailHeight Height of tail section in pixels
     * @param headHeight Height of head section in pixels
     * @return Sliced parts (tail, body, head)
     */
    fun sliceHoldAtlas(
        image: BufferedImage,
        tailHeight: Int,
        headHeight: Int
    ): SlicedHoldParts {
        val width = image.width
        val height = image.height

        // Constrain dimensions
        val tailH = tailHeight.coerceIn(1, height - 2)
        val headH = headHeight.coerceIn(1, height - 2)
        val bodyH = (height - tailH - headH).coerceAtLeast(1)

        // Slice regions
        val tailRegion = SliceRegion(0, 0, width, tailH)
        val bodyRegion = SliceRegion(0, tailH, width, bodyH)
        val headRegion = SliceRegion(0, tailH + bodyH, width, headH)

        return SlicedHoldParts(
            tail = sliceImage(image, tailRegion),
            body = sliceImage(image, bodyRegion),
            head = sliceImage(image, headRegion)
        )
    }

    /**
     * Slice hit effect sprite atlas into individual frames
     *
     * @param atlas The sprite atlas image
     * @param gridX Number of columns
     * @param gridY Number of rows
     * @return List of frames (row-major order)
     */
    fun sliceHitEffectAtlas(
        atlas: BufferedImage,
        gridX: Int,
        gridY: Int
    ): List<BufferedImage> {
        val frameWidth = atlas.width / gridX
        val frameHeight = atlas.height / gridY

        val frames = mutableListOf<BufferedImage>()

        for (row in 0 until gridY) {
            for (col in 0 until gridX) {
                val x = col * frameWidth
                val y = row * frameHeight
                val region = SliceRegion(x, y, frameWidth, frameHeight)
                frames.add(sliceImage(atlas, region))
            }
        }

        return frames
    }

    /**
     * Tint image with color
     *
     * @param image Source image
     * @param color RGBA color to apply
     * @param preserveAlpha Whether to preserve original alpha channel
     */
    fun tintImage(
        image: BufferedImage,
        color: core.resource.animation.RGBA,
        preserveAlpha: Boolean = true
    ): BufferedImage {
        val tinted = BufferedImage(image.width, image.height, BufferedImage.TYPE_INT_ARGB)

        for (y in 0 until image.height) {
            for (x in 0 until image.width) {
                val pixel = image.getRGB(x, y)
                val alpha = (pixel shr 24) and 0xFF
                val red = (pixel shr 16) and 0xFF
                val green = (pixel shr 8) and 0xFF
                val blue = (pixel shr 0) and 0xFF

                // Apply color tint
                val newRed = (red * color.r / 255).coerceIn(0, 255)
                val newGreen = (green * color.g / 255).coerceIn(0, 255)
                val newBlue = (blue * color.b / 255).coerceIn(0, 255)
                val newAlpha = if (preserveAlpha) alpha else (alpha * color.a / 255).coerceIn(0, 255)

                val newPixel = (newAlpha shl 24) or (newRed shl 16) or (newGreen shl 8) or newBlue
                tinted.setRGB(x, y, newPixel)
            }
        }

        return tinted
    }

    /**
     * Create repeated pattern from image
     *
     * @param source Source image to repeat
     * @param targetHeight Target height for the repeated pattern
     */
    fun repeatVertical(source: BufferedImage, targetHeight: Int): BufferedImage {
        val width = source.width
        val height = targetHeight.coerceAtLeast(1)

        val result = BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB)
        val g = result.createGraphics()

        var y = 0
        while (y < height) {
            val remainingHeight = height - y
            val drawHeight = minOf(source.height, remainingHeight)
            g.drawImage(source, 0, y, width, y + drawHeight, 0, 0, width, drawHeight, null)
            y += drawHeight
        }

        g.dispose()
        return result
    }

    /**
     * Get image dimensions without fully decoding
     */
    fun getImageDimensions(bytes: ByteArray): Pair<Int, Int>? {
        return try {
            ByteArrayInputStream(bytes).use { input ->
                val readers = ImageIO.getImageReadersByFormatName("png")
                if (readers.hasNext()) {
                    val reader = readers.next()
                    reader.input = ImageIO.createImageInputStream(input)
                    val width = reader.getWidth(0)
                    val height = reader.getHeight(0)
                    reader.dispose()
                    Pair(width, height)
                } else {
                    null
                }
            }
        } catch (e: Exception) {
            null
        }
    }
}
