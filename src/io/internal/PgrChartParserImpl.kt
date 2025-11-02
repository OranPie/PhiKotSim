package io.internal

import core.chart.*
import core.chart.events.*
import io.ChartFormat
import io.ChartParser
import io.CoordinateSystem
import org.json.JSONArray
import org.json.JSONObject

/**
 * Internal implementation of PGR (Phigros) chart parser
 * Converts PGR JSON to unified Chart object
 */
internal class PgrChartParserImpl : ChartParser {

    override val supportedFormat = ChartFormat.PGR

    /**
     * Parse PGR JSON string to Chart
     */
    override fun parse(jsonString: String): Chart {
        val root = JSONObject(jsonString)
        val formatVersion = root.getInt("formatVersion")
        val offset = root.getDouble("offset")
        val judgeLineList = root.getJSONArray("judgeLineList")

        // Create metadata (PGR doesn't have rich metadata)
        val meta = ChartMeta(
            name = "Unknown",
            composer = "Unknown",
            charter = "Unknown",
            song = "song.mp3",
            level = "Unknown",
            offsetMs = offset
        )

        // Parse judge lines
        val lines = mutableListOf<JudgeLine>()
        for (i in 0 until judgeLineList.length()) {
            val lineJson = judgeLineList.getJSONObject(i)
            lines.add(parseJudgeLine(lineJson, formatVersion))
        }

        // PGR uses per-line BPM, so no global BPMList
        return Chart(
            meta = meta,
            judgeLines = lines,
            bpmList = null  // PGR mode
        )
    }

    private fun parseJudgeLine(json: JSONObject, formatVersion: Int): JudgeLine {
        val bpm = json.getDouble("bpm")

        // Parse notes
        val notesAbove = parseNotes(json.getJSONArray("notesAbove"), above = 1, bpm)
        val notesBelow = parseNotes(json.getJSONArray("notesBelow"), above = 0, bpm)
        val allNotes = notesAbove + notesBelow

        // Parse events
        val eventLayer = parseEvents(json, formatVersion, bpm)

        return JudgeLine(
            singleBPM = bpm,  // PGR uses single BPM per line
            eventLayers = listOf(eventLayer),
            notes = allNotes
        )
    }

    private fun parseNotes(
        notesArray: JSONArray,
        above: Int,
        bpm: Double
    ): List<Note> {
        val notes = mutableListOf<Note>()

        for (i in 0 until notesArray.length()) {
            val noteJson = notesArray.getJSONObject(i)

            val type = noteJson.getInt("type")
            val timeMs = noteJson.getDouble("time")
            val positionX = noteJson.getDouble("positionX")
            val holdTime = noteJson.getDouble("holdTime")
            val speed = noteJson.getDouble("speed")

            // Convert time from milliseconds to beats
            val beat = msToBeat(timeMs, bpm)
            val holdBeat = msToBeat(holdTime, bpm)

            // Normalize positionX (PGR uses arbitrary float values, need to map to 0-1)
            // Assume range is approximately -10 to 10, center at 0
            val normalizedX = ((positionX + 10.0) / 20.0).coerceIn(0.0, 1.0)

            notes.add(
                Note(
                    above = above,
                    startTime = Beat.fromDouble(beat),
                    endTime = Beat.fromDouble(beat + holdBeat),
                    positionX = normalizedX,
                    speed = speed,
                    type = when (type) {
                        1 -> NoteType.TAP      // PGR: 1=Tap
                        2 -> NoteType.DRAG     // PGR: 2=Drag
                        3 -> NoteType.HOLD     // PGR: 3=Hold
                        4 -> NoteType.FLICK    // PGR: 4=Flick
                        else -> NoteType.TAP
                    }
                )
            )
        }

        return notes
    }

    private fun parseEvents(
        json: JSONObject,
        formatVersion: Int,
        bpm: Double
    ): EventLayer {
        val speedEvents = parseSpeedEvents(json.getJSONArray("speedEvents"), bpm)
        val (moveXEvents, moveYEvents) = parseMoveEvents(
            json.getJSONArray("judgeLineMoveEvents"),
            formatVersion,
            bpm
        )

        // PGR doesn't have alpha or rotate events - use defaults
        val defaultAlpha = NormalEvent.AlphaEvent(
            start = 255.0,
            startTime = Beat(0, 0, 1),
            end = 255.0,
            endTime = Beat(9999999, 0, 1)
        )

        val defaultRotate = NormalEvent.RotateEvent(
            start = 0.0,
            startTime = Beat(0, 0, 1),
            end = 0.0,
            endTime = Beat(9999999, 0, 1)
        )

        return EventLayer(
            moveXEvents = moveXEvents,
            moveYEvents = moveYEvents,
            alphaEvents = listOf(defaultAlpha),
            rotateEvents = listOf(defaultRotate),
            noteSpeedEvents = speedEvents
        )
    }

    private fun parseSpeedEvents(
        speedArray: JSONArray,
        bpm: Double
    ): List<NormalEvent.NoteSpeedEvent> {
        val events = mutableListOf<NormalEvent.NoteSpeedEvent>()

        for (i in 0 until speedArray.length()) {
            val eventJson = speedArray.getJSONObject(i)
            val startTime = eventJson.getDouble("startTime")
            val endTime = eventJson.getDouble("endTime")
            val value = eventJson.getDouble("value")

            events.add(
                NormalEvent.NoteSpeedEvent(
                    start = value,
                    end = value,  // PGR speed events are constant within range
                    startTime = Beat.fromDouble(msToBeat(startTime, bpm)),
                    endTime = Beat.fromDouble(msToBeat(endTime, bpm))
                )
            )
        }

        return events
    }

    private fun parseMoveEvents(
        moveArray: JSONArray,
        formatVersion: Int,
        bpm: Double
    ): Pair<List<NormalEvent.MoveXEvent>, List<NormalEvent.MoveYEvent>> {
        val moveXEvents = mutableListOf<NormalEvent.MoveXEvent>()
        val moveYEvents = mutableListOf<NormalEvent.MoveYEvent>()

        for (i in 0 until moveArray.length()) {
            val eventJson = moveArray.getJSONObject(i)
            val startTime = eventJson.getDouble("startTime")
            val endTime = eventJson.getDouble("endTime")

            val (startX, startY, endX, endY) = when (formatVersion) {
                1 -> {
                    // Format v1: encoded as 1000*x + y
                    val startEncoded = eventJson.getDouble("start")
                    val endEncoded = eventJson.getDouble("end")
                    val (sx, sy) = CoordinateSystem.PGRv1.encodedToNormalized(startEncoded)
                    val (ex, ey) = CoordinateSystem.PGRv1.encodedToNormalized(endEncoded)
                    listOf(sx, sy, ex, ey)
                }
                3 -> {
                    // Format v3: separate x and y (already normalized 0-1)
                    val startX = eventJson.getDouble("start")
                    val startY = eventJson.getDouble("start2")
                    val endX = eventJson.getDouble("end")
                    val endY = eventJson.getDouble("end2")
                    val (sx, sy) = CoordinateSystem.PGRv3.toNormalized(startX, startY)
                    val (ex, ey) = CoordinateSystem.PGRv3.toNormalized(endX, endY)
                    listOf(sx, sy, ex, ey)
                }
                else -> throw IllegalArgumentException("Unsupported PGR format version: $formatVersion")
            }

            moveXEvents.add(
                NormalEvent.MoveXEvent(
                    start = startX,
                    end = endX,
                    startTime = Beat.fromDouble(msToBeat(startTime, bpm)),
                    endTime = Beat.fromDouble(msToBeat(endTime, bpm))
                )
            )

            moveYEvents.add(
                NormalEvent.MoveYEvent(
                    start = startY,
                    end = endY,
                    startTime = Beat.fromDouble(msToBeat(startTime, bpm)),
                    endTime = Beat.fromDouble(msToBeat(endTime, bpm))
                )
            )
        }

        return Pair(moveXEvents, moveYEvents)
    }

    /**
     * Convert milliseconds to beats using constant BPM
     * Formula: beat = (timeMs / 1000) * (BPM / 60)
     */
    private fun msToBeat(timeMs: Double, bpm: Double): Double {
        return (timeMs / 1000.0) * (bpm / 60.0)
    }

    /**
     * Convert beats to milliseconds using constant BPM
     * Formula: timeMs = beat * (60 / BPM) * 1000
     */
    private fun beatToMs(beat: Double, bpm: Double): Double {
        return beat * (60.0 / bpm) * 1000.0
    }
}
