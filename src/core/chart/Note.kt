package core.chart

import core.chart.events.RGB
import java.util.UUID
import kotlin.math.cos
import kotlin.math.sin

/**
 * Note type enumeration
 */
enum class NoteType(val value: Int) {
    TAP(1),
    HOLD(2),
    FLICK(3),
    DRAG(4);

    companion object {
        fun fromInt(value: Int): NoteType = entries.find { it.value == value }
            ?: throw IllegalArgumentException("Invalid note type: $value")
    }
}

/**
 * Note data class representing a single note in the chart
 */
data class Note(
    val id: UUID = UUID.randomUUID(),
    val above: Int = 1,
    val alpha: Int = 255,
    val endTime: Beat,
    val startTime: Beat,
    val isFake: Int = 0,
    val positionX: Double,
    val size: Double = 1.0,
    val speed: Double = 1.0,
    val type: NoteType,
    val visibleTime: Double = 999999.0,
    val yOffset: Double = 0.0,
    val hitsound: String? = null,
    val color: RGB = RGB(255, 255, 255)
) {
    init {
        require(alpha in 0..255) { "Alpha must be in range 0-255" }
        require(positionX in 0.0..1.0) { "PositionX must be in range 0.0-1.0" }
        require(yOffset in 0.0..1.0) { "YOffset must be in range 0.0-1.0" }
    }

    /**
     * Whether this note falls from above the line (1) or below (!= 1)
     */
    val isAbove: Boolean
        get() = above == 1

    /**
     * Whether this note is fake (visual only, doesn't count for scoring)
     */
    val isFakeNote: Boolean
        get() = isFake == 1

    /**
     * Check if this is a hold note
     */
    val isHold: Boolean
        get() = type == NoteType.HOLD

    /**
     * Get the duration of the note in beats (for hold notes)
     */
    val duration: Double
        get() = endTime.value - startTime.value
}

/**
 * Calculate note position and rendering information at a specific time
 *
 * @param note The note to calculate position for
 * @param currentBeat Current beat in the song
 * @param judgeLineState Simplified judge line state (position, rotation, note speed)
 * @param bpmProvider BPM provider for time conversions (supports both Global and Single BPM modes)
 * @return NoteRenderInfo containing position and visual properties, or null if note is not visible
 */
fun calculateNoteRenderInfo(
    note: Note,
    currentBeat: Double,
    judgeLineState: JudgeLineState,
    bpmProvider: BPMProvider
): NoteRenderInfo? {
    val noteBeat = note.startTime.value

    // Calculate time until note hits the judge line (in beats)
    val beatDelta = noteBeat - currentBeat

    // Convert beat delta to time delta (seconds)
    val currentTime = bpmProvider.beat2sec(currentBeat)
    val noteTime = bpmProvider.beat2sec(noteBeat)
    val timeDelta = noteTime - currentTime

    // Check if note is visible
    if (timeDelta > note.visibleTime || timeDelta < -1.0) {
        return null // Note is not visible yet or already passed
    }

    // Calculate note distance from judge line
    // Speed is in units of 120/900 per second normalized height
    val baseSpeed = judgeLineState.noteSpeed * note.speed
    val distance = timeDelta * baseSpeed * (120.0 / 900.0)

    // Apply yOffset
    val adjustedDistance = distance + note.yOffset

    // Calculate angle for note movement
    // Notes move perpendicular to the judge line
    val rotationRad = Math.toRadians(judgeLineState.rotation % 360.0)

    // Direction: above means moving downward toward line, below means upward
    val direction = if (note.isAbove) -1.0 else 1.0

    // Calculate offset perpendicular to the judge line
    // Perpendicular to rotation is (rotation + 90 degrees)
    val perpAngle = rotationRad + Math.PI / 2.0

    val offsetX = direction * adjustedDistance * cos(perpAngle)
    val offsetY = direction * adjustedDistance * sin(perpAngle)

    // Calculate note position along the judge line based on positionX
    // positionX is relative to judge line center, perpendicular to movement direction
    val lineAngle = rotationRad
    val lineOffsetX = (note.positionX - 0.5) * cos(lineAngle)
    val lineOffsetY = (note.positionX - 0.5) * sin(lineAngle)

    // Final position
    val finalX = judgeLineState.centerX + lineOffsetX + offsetX
    val finalY = judgeLineState.centerY + lineOffsetY + offsetY

    return NoteRenderInfo(
        position = Position2D(finalX, finalY),
        alpha = note.alpha,
        color = note.color,
        size = note.size,
        isFake = note.isFakeNote,
        hitsound = note.hitsound
    )
}

/**
 * Calculate hold note rendering information (both head and tail)
 *
 * @param note The hold note to calculate
 * @param currentBeat Current beat in the song
 * @param judgeLineState Simplified judge line state (position, rotation, note speed)
 * @param bpmProvider BPM provider for time conversions (supports both Global and Single BPM modes)
 * @return Pair of (head NoteRenderInfo, tail NoteRenderInfo), or null if not visible
 */
fun calculateHoldNoteRenderInfo(
    note: Note,
    currentBeat: Double,
    judgeLineState: JudgeLineState,
    bpmProvider: BPMProvider
): Pair<NoteRenderInfo, NoteRenderInfo>? {
    require(note.isHold) { "Note must be a hold note" }

    // Calculate head position
    val headNote = note.copy(endTime = note.startTime)
    val headInfo = calculateNoteRenderInfo(headNote, currentBeat, judgeLineState, bpmProvider)
        ?: return null

    // Calculate tail position
    val tailNote = note.copy(startTime = note.endTime)
    val tailInfo = calculateNoteRenderInfo(tailNote, currentBeat, judgeLineState, bpmProvider)
        ?: return null

    return Pair(headInfo, tailInfo)
}
