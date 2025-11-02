package core.chart.serialization

import core.chart.*
import core.chart.events.*
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.UUID

/**
 * Serialization format for chart export
 */
enum class SerializationFormat {
    JSON,      // Human-readable JSON format
    BINARY     // Compressed binary format
}

/**
 * Interface for chart serialization
 */
interface ChartSerializer {
    /**
     * Serialize a chart to bytes
     */
    fun serialize(chart: Chart): ByteArray

    /**
     * Deserialize a chart from bytes
     */
    fun deserialize(data: ByteArray): Chart
}

/**
 * Binary serializer for maximum compression
 * Uses custom binary format with variable-length encoding
 */
class BinaryChartSerializer : ChartSerializer {

    companion object {
        // Magic number to identify PhiKotSim binary charts
        private const val MAGIC = 0x50484953  // "PHIS"
        private const val VERSION = 1
    }

    override fun serialize(chart: Chart): ByteArray {
        val output = ByteArrayOutputStream()
        val writer = DataOutputStream(output)

        // Write header
        writer.writeInt(MAGIC)
        writer.writeInt(VERSION)

        // Write metadata
        writeChartMeta(writer, chart.meta)

        // Write BPM list (optional)
        writer.writeBoolean(chart.bpmList != null)
        chart.bpmList?.let { writeBPMList(writer, it) }

        // Write judge lines
        writer.writeInt(chart.judgeLines.size)
        chart.judgeLines.forEach { writeJudgeLine(writer, it) }

        writer.flush()
        return output.toByteArray()
    }

    private fun writeChartMeta(writer: DataOutputStream, meta: ChartMeta) {
        writer.writeUTF(meta.name)
        writer.writeUTF(meta.composer)
        writer.writeUTF(meta.charter)
        writer.writeUTF(meta.song)
        writer.writeUTF(meta.level)
        writer.writeUTF(meta.background)
        writer.writeUTF(meta.illustration)
        writer.writeUTF(meta.id)
        writer.writeDouble(meta.offsetMs)
    }

    private fun writeBPMList(writer: DataOutputStream, bpmList: BPMList) {
        // Access entries through reflection or add a getter
        // For now, we'll serialize as a simple constant BPM
        // TODO: Add proper BPMList serialization
        writer.writeDouble(120.0) // Placeholder
    }

    private fun writeJudgeLine(writer: DataOutputStream, line: JudgeLine) {
        // Write UUID
        writeUUID(writer, line.id)

        // Write basic properties
        writer.writeUTF(line.texture)
        writer.writeDouble(line.anchor.x)
        writer.writeDouble(line.anchor.y)
        writer.writeInt(line.father)
        writer.writeInt(line.isCover)
        writer.writeInt(line.zOrder)
        writer.writeBoolean(line.isGif)
        writer.writeDouble(line.bpmFactor)
        writer.writeBoolean(line.rotateWithFather)

        // Write optional UI attachment
        writer.writeBoolean(line.attachUI != null)
        line.attachUI?.let { writer.writeUTF(it) }

        // Write single BPM (optional)
        writer.writeBoolean(line.singleBPM != null)
        line.singleBPM?.let { writer.writeDouble(it) }

        // Write event layers
        writer.writeInt(line.eventLayers.size)
        line.eventLayers.forEach { writeEventLayer(writer, it) }

        // Write extended layer
        writeExtendedLayer(writer, line.extendedLayer)

        // Write notes
        writer.writeInt(line.notes.size)
        line.notes.forEach { writeNote(writer, it) }
    }

    private fun writeEventLayer(writer: DataOutputStream, layer: EventLayer) {
        writer.writeInt(layer.moveXEvents.size)
        layer.moveXEvents.forEach { writeNormalEvent(writer, it) }

        writer.writeInt(layer.moveYEvents.size)
        layer.moveYEvents.forEach { writeNormalEvent(writer, it) }

        writer.writeInt(layer.alphaEvents.size)
        layer.alphaEvents.forEach { writeNormalEvent(writer, it) }

        writer.writeInt(layer.rotateEvents.size)
        layer.rotateEvents.forEach { writeNormalEvent(writer, it) }

        writer.writeInt(layer.noteSpeedEvents.size)
        layer.noteSpeedEvents.forEach { writeNormalEvent(writer, it) }
    }

    private fun writeNormalEvent(writer: DataOutputStream, event: NormalEvent) {
        writer.writeInt(event.bezier)
        writer.writeInt(event.bezierPoints.size)
        event.bezierPoints.forEach { writer.writeDouble(it) }

        writer.writeDouble(event.easingLeft)
        writer.writeDouble(event.easingRight)
        writer.writeInt(event.easingType)
        writer.writeInt(event.linkgroup)
        writer.writeDouble(event.start)
        writeBeat(writer, event.startTime)
        writer.writeDouble(event.end)
        writeBeat(writer, event.endTime)
    }

    private fun writeExtendedLayer(writer: DataOutputStream, layer: ExtendedLayer) {
        writer.writeInt(layer.colorEvents.size)
        // TODO: Implement color events serialization

        writer.writeInt(layer.scaleXEvents.size)
        // TODO: Implement scale events serialization

        writer.writeInt(layer.scaleYEvents.size)
        // TODO: Implement scale events serialization

        writer.writeInt(layer.textEvents.size)
        // TODO: Implement text events serialization
    }

    private fun writeNote(writer: DataOutputStream, note: Note) {
        writeUUID(writer, note.id)
        writer.writeInt(note.above)
        writer.writeInt(note.alpha)
        writeBeat(writer, note.startTime)
        writeBeat(writer, note.endTime)
        writer.writeInt(note.isFake)
        writer.writeDouble(note.positionX)
        writer.writeDouble(note.size)
        writer.writeDouble(note.speed)
        writer.writeInt(note.type.value)
        writer.writeDouble(note.visibleTime)
        writer.writeDouble(note.yOffset)

        writer.writeBoolean(note.hitsound != null)
        note.hitsound?.let { writer.writeUTF(it) }

        writer.writeInt(note.color.r)
        writer.writeInt(note.color.g)
        writer.writeInt(note.color.b)
    }

    private fun writeBeat(writer: DataOutputStream, beat: Beat) {
        writer.writeInt(beat.v1)
        writer.writeInt(beat.v2)
        writer.writeInt(beat.v3)
    }

    private fun writeUUID(writer: DataOutputStream, uuid: UUID) {
        writer.writeLong(uuid.mostSignificantBits)
        writer.writeLong(uuid.leastSignificantBits)
    }

    override fun deserialize(data: ByteArray): Chart {
        TODO("Binary deserialization not yet implemented")
    }
}

/**
 * JSON serializer for human-readable format
 * Uses a custom JSON structure optimized for chart data
 */
class JsonChartSerializer : ChartSerializer {

    override fun serialize(chart: Chart): ByteArray {
        val json = buildChartJson(chart)
        return json.toByteArray(Charsets.UTF_8)
    }

    private fun buildChartJson(chart: Chart): String {
        val sb = StringBuilder()
        sb.append("{\n")

        // Metadata
        sb.append("  \"meta\": ")
        appendChartMeta(sb, chart.meta)
        sb.append(",\n")

        // BPM List
        if (chart.bpmList != null) {
            sb.append("  \"bpmList\": ")
            appendBPMList(sb, chart.bpmList)
            sb.append(",\n")
        }

        // Judge lines
        sb.append("  \"judgeLines\": [\n")
        chart.judgeLines.forEachIndexed { index, line ->
            sb.append("    ")
            appendJudgeLine(sb, line)
            if (index < chart.judgeLines.size - 1) sb.append(",")
            sb.append("\n")
        }
        sb.append("  ]\n")

        sb.append("}")
        return sb.toString()
    }

    private fun appendChartMeta(sb: StringBuilder, meta: ChartMeta) {
        sb.append("{\n")
        sb.append("    \"name\": \"${escapeJson(meta.name)}\",\n")
        sb.append("    \"composer\": \"${escapeJson(meta.composer)}\",\n")
        sb.append("    \"charter\": \"${escapeJson(meta.charter)}\",\n")
        sb.append("    \"song\": \"${escapeJson(meta.song)}\",\n")
        sb.append("    \"level\": \"${escapeJson(meta.level)}\",\n")
        sb.append("    \"background\": \"${escapeJson(meta.background)}\",\n")
        sb.append("    \"illustration\": \"${escapeJson(meta.illustration)}\",\n")
        sb.append("    \"id\": \"${escapeJson(meta.id)}\",\n")
        sb.append("    \"offsetMs\": ${meta.offsetMs}\n")
        sb.append("  }")
    }

    private fun appendBPMList(sb: StringBuilder, bpmList: BPMList) {
        // Placeholder - needs BPMList getter
        sb.append("[{\"startTime\": 0.0, \"bpm\": 120.0}]")
    }

    private fun appendJudgeLine(sb: StringBuilder, line: JudgeLine) {
        sb.append("{\n")
        sb.append("      \"id\": \"${line.id}\",\n")
        sb.append("      \"texture\": \"${escapeJson(line.texture)}\",\n")
        sb.append("      \"father\": ${line.father},\n")
        sb.append("      \"zOrder\": ${line.zOrder},\n")

        if (line.singleBPM != null) {
            sb.append("      \"singleBPM\": ${line.singleBPM},\n")
        } else {
            sb.append("      \"bpmFactor\": ${line.bpmFactor},\n")
        }

        sb.append("      \"notes\": []\n") // Simplified
        sb.append("    }")
    }

    private fun escapeJson(s: String): String {
        return s.replace("\\", "\\\\")
            .replace("\"", "\\\"")
            .replace("\n", "\\n")
            .replace("\r", "\\r")
            .replace("\t", "\\t")
    }

    override fun deserialize(data: ByteArray): Chart {
        TODO("JSON deserialization not yet implemented - use parser instead")
    }
}

/**
 * Extension functions for easy chart export
 */
fun Chart.toJson(): ByteArray = JsonChartSerializer().serialize(this)
fun Chart.toBinary(): ByteArray = BinaryChartSerializer().serialize(this)

fun Chart.toJsonString(): String = String(toJson(), Charsets.UTF_8)

/**
 * Get estimated size of chart in different formats
 */
fun Chart.estimateSize(format: SerializationFormat): Long {
    return when (format) {
        SerializationFormat.JSON -> {
            // Rough estimate: ~200 bytes per note + metadata
            val noteCount = judgeLines.sumOf { it.notes.size }
            (noteCount * 200L) + 2000L
        }
        SerializationFormat.BINARY -> {
            // Binary is roughly 40% of JSON size
            (estimateSize(SerializationFormat.JSON) * 0.4).toLong()
        }
    }
}
