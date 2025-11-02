package io.internal

import core.chart.*
import core.chart.events.*
import io.ChartFormat
import io.ChartParser
import io.CoordinateSystem
import org.json.JSONArray
import org.json.JSONObject

/**
 * Internal implementation of RPE (Re: PhiEdit) chart parser
 * Converts RPE JSON to unified Chart object
 */
internal class RpeChartParserImpl : ChartParser {

    override val supportedFormat = ChartFormat.RPE

    /**
     * Parse RPE JSON string to Chart
     */
    override fun parse(jsonString: String): Chart {
        val root = JSONObject(jsonString)

        // Parse metadata
        val metaJson = root.getJSONObject("META")
        val meta = parseMetadata(metaJson)

        // Parse global BPM list
        val bpmListJson = root.getJSONArray("BPMList")
        val bpmList = parseBPMList(bpmListJson)

        // Parse judge lines
        val judgeLineListJson = root.getJSONArray("judgeLineList")
        val judgeLines = parseJudgeLines(judgeLineListJson)

        return Chart(
            meta = meta,
            bpmList = bpmList,
            judgeLines = judgeLines
        )
    }

    private fun parseMetadata(json: JSONObject): ChartMeta {
        return ChartMeta(
            name = json.optString("name", "Unknown"),
            composer = json.optString("composer", "Unknown"),
            charter = json.optString("charter", "Unknown"),
            song = json.optString("song", "song.mp3"),
            level = json.optString("level", "Unknown"),
            background = json.optString("background", ""),
            illustration = json.optString("illustration", ""),
            id = json.optString("id", ""),
            offsetMs = json.optDouble("offset", 0.0)
        )
    }

    private fun parseBPMList(json: JSONArray): BPMList {
        val entries = mutableListOf<BPMEntry>()

        for (i in 0 until json.length()) {
            val entryJson = json.getJSONObject(i)
            val bpm = entryJson.getDouble("bpm")
            val startTimeArray = entryJson.getJSONArray("startTime")
            val startTime = parseBeatArray(startTimeArray)

            entries.add(BPMEntry(startTime.value, bpm))
        }

        return BPMList(entries)
    }

    private fun parseJudgeLines(json: JSONArray): List<JudgeLine> {
        val lines = mutableListOf<JudgeLine>()

        for (i in 0 until json.length()) {
            val lineJson = json.getJSONObject(i)
            lines.add(parseJudgeLine(lineJson))
        }

        return lines
    }

    private fun parseJudgeLine(json: JSONObject): JudgeLine {
        val name = json.optString("Name", "Untitled")
        val texture = json.optString("Texture", "line.png")
        val bpmFactor = json.optDouble("bpmfactor", 1.0)
        val father = json.optInt("father", -1)
        val isCover = json.optInt("isCover", 1)
        val zOrder = json.optInt("zOrder", 0)

        // Parse event layers
        val eventLayersJson = json.optJSONArray("eventLayers") ?: JSONArray()
        val eventLayers = parseEventLayers(eventLayersJson)

        // Parse extended layer
        val extendedJson = json.optJSONObject("extended")
        val extendedLayer = if (extendedJson != null) {
            parseExtendedLayer(extendedJson)
        } else {
            ExtendedLayer()
        }

        // Parse notes
        val notesJson = json.optJSONArray("notes") ?: JSONArray()
        val notes = parseNotes(notesJson)

        return JudgeLine(
            texture = texture,
            bpmFactor = bpmFactor,
            father = father,
            isCover = isCover,
            notes = notes,
            zOrder = zOrder,
            eventLayers = eventLayers,
            extendedLayer = extendedLayer
        )
    }

    private fun parseEventLayers(json: JSONArray): List<EventLayer> {
        val layers = mutableListOf<EventLayer>()

        for (i in 0 until json.length()) {
            val layerJson = json.getJSONObject(i)
            layers.add(parseEventLayer(layerJson))
        }

        return layers
    }

    private fun parseEventLayer(json: JSONObject): EventLayer {
        val moveXEvents = parseNormalEvents<NormalEvent.MoveXEvent>(
            json.optJSONArray("moveXEvents") ?: JSONArray()
        ) { start, end, startTime, endTime, bezier, bezierPoints, easingLeft, easingRight, easingType, linkgroup ->
            // RPE uses RPE coordinate system, convert to normalized
            val (normStart, _) = CoordinateSystem.RPE.toNormalized(start, 0.0)
            val (normEnd, _) = CoordinateSystem.RPE.toNormalized(end, 0.0)
            NormalEvent.MoveXEvent(
                start = normStart,
                end = normEnd,
                startTime = startTime,
                endTime = endTime,
                bezier = bezier,
                bezierPoints = bezierPoints,
                easingLeft = easingLeft,
                easingRight = easingRight,
                easingType = easingType,
                linkgroup = linkgroup
            )
        }

        val moveYEvents = parseNormalEvents<NormalEvent.MoveYEvent>(
            json.optJSONArray("moveYEvents") ?: JSONArray()
        ) { start, end, startTime, endTime, bezier, bezierPoints, easingLeft, easingRight, easingType, linkgroup ->
            val (_, normStart) = CoordinateSystem.RPE.toNormalized(0.0, start)
            val (_, normEnd) = CoordinateSystem.RPE.toNormalized(0.0, end)
            NormalEvent.MoveYEvent(
                start = normStart,
                end = normEnd,
                startTime = startTime,
                endTime = endTime,
                bezier = bezier,
                bezierPoints = bezierPoints,
                easingLeft = easingLeft,
                easingRight = easingRight,
                easingType = easingType,
                linkgroup = linkgroup
            )
        }

        val alphaEvents = parseNormalEvents<NormalEvent.AlphaEvent>(
            json.optJSONArray("alphaEvents") ?: JSONArray()
        ) { start, end, startTime, endTime, bezier, bezierPoints, easingLeft, easingRight, easingType, linkgroup ->
            NormalEvent.AlphaEvent(
                start = start / 255.0,  // Normalize 0-255 to 0-1
                end = end / 255.0,
                startTime = startTime,
                endTime = endTime,
                bezier = bezier,
                bezierPoints = bezierPoints,
                easingLeft = easingLeft,
                easingRight = easingRight,
                easingType = easingType,
                linkgroup = linkgroup
            )
        }

        val rotateEvents = parseNormalEvents<NormalEvent.RotateEvent>(
            json.optJSONArray("rotateEvents") ?: JSONArray()
        ) { start, end, startTime, endTime, bezier, bezierPoints, easingLeft, easingRight, easingType, linkgroup ->
            NormalEvent.RotateEvent(
                start = start,
                end = end,
                startTime = startTime,
                endTime = endTime,
                bezier = bezier,
                bezierPoints = bezierPoints,
                easingLeft = easingLeft,
                easingRight = easingRight,
                easingType = easingType,
                linkgroup = linkgroup
            )
        }

        val speedEvents = parseNormalEvents<NormalEvent.NoteSpeedEvent>(
            json.optJSONArray("speedEvents") ?: JSONArray()
        ) { start, end, startTime, endTime, bezier, bezierPoints, easingLeft, easingRight, easingType, linkgroup ->
            NormalEvent.NoteSpeedEvent(
                start = start,
                end = end,
                startTime = startTime,
                endTime = endTime,
                bezier = bezier,
                bezierPoints = bezierPoints,
                easingLeft = easingLeft,
                easingRight = easingRight,
                easingType = easingType,
                linkgroup = linkgroup
            )
        }

        return EventLayer(
            moveXEvents = moveXEvents,
            moveYEvents = moveYEvents,
            alphaEvents = alphaEvents,
            rotateEvents = rotateEvents,
            noteSpeedEvents = speedEvents
        )
    }

    private inline fun <reified T : NormalEvent> parseNormalEvents(
        json: JSONArray,
        factory: (Double, Double, Beat, Beat, Int, List<Double>, Double, Double, Int, Int) -> T
    ): List<T> {
        val events = mutableListOf<T>()

        for (i in 0 until json.length()) {
            val eventJson = json.getJSONObject(i)

            val start = eventJson.getDouble("start")
            val end = eventJson.getDouble("end")
            val startTime = parseBeatArray(eventJson.getJSONArray("startTime"))
            val endTime = parseBeatArray(eventJson.getJSONArray("endTime"))
            val bezier = eventJson.optInt("bezier", 0)
            val bezierPointsArray = eventJson.optJSONArray("bezierPoints") ?: JSONArray()
            val bezierPoints = (0 until bezierPointsArray.length()).map { bezierPointsArray.getDouble(it) }
            val easingLeft = eventJson.optDouble("easingLeft", 0.0)
            val easingRight = eventJson.optDouble("easingRight", 1.0)
            val easingType = eventJson.optInt("easingType", 1)
            val linkgroup = eventJson.optInt("linkgroup", 0)

            events.add(
                factory(start, end, startTime, endTime, bezier, bezierPoints, easingLeft, easingRight, easingType, linkgroup)
            )
        }

        return events
    }

    private fun parseExtendedLayer(json: JSONObject): ExtendedLayer {
        // TODO: Implement extended events parsing
        // For now, return empty extended layer
        return ExtendedLayer()
    }

    private fun parseNotes(json: JSONArray): List<Note> {
        val notes = mutableListOf<Note>()

        for (i in 0 until json.length()) {
            val noteJson = json.getJSONObject(i)

            val above = noteJson.optInt("above", 1)
            val alpha = noteJson.optInt("alpha", 255)
            val startTime = parseBeatArray(noteJson.getJSONArray("startTime"))
            val endTime = parseBeatArray(noteJson.getJSONArray("endTime"))
            val isFake = noteJson.optInt("isFake", 0)
            val positionX = noteJson.getDouble("positionX")
            val size = noteJson.optDouble("size", 1.0)
            val speed = noteJson.optDouble("speed", 1.0)
            val type = noteJson.getInt("type")
            val visibleTime = noteJson.optDouble("visibleTime", 999999.0)
            val yOffset = noteJson.optDouble("yOffset", 0.0)

            notes.add(
                Note(
                    above = above,
                    alpha = alpha,
                    startTime = startTime,
                    endTime = endTime,
                    isFake = isFake,
                    positionX = positionX,
                    size = size,
                    speed = speed,
                    type = when (type) {
                        1 -> NoteType.TAP      // RPE: 1=Tap
                        2 -> NoteType.HOLD     // RPE: 2=Hold
                        3 -> NoteType.FLICK    // RPE: 3=Flick
                        4 -> NoteType.DRAG     // RPE: 4=Drag
                        else -> NoteType.TAP
                    },
                    visibleTime = visibleTime,
                    yOffset = yOffset
                )
            )
        }

        return notes
    }

    /**
     * Parse RPE beat array [v1, v2, v3] to Beat object
     */
    private fun parseBeatArray(json: JSONArray): Beat {
        require(json.length() == 3) { "Beat array must have exactly 3 elements" }
        return Beat(
            v1 = json.getInt(0),
            v2 = json.getInt(1),
            v3 = json.getInt(2)
        )
    }
}
