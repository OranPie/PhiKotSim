package core.chart

import core.chart.events.RGB
import java.util.UUID

/**
 * Judge line class representing a single judge line in the chart
 */
data class JudgeLine(
    val id: UUID = UUID.randomUUID(),
    val texture: String = "line.png",
    val anchor: Anchor = Anchor(0.5, 0.5),
    val eventLayers: List<EventLayer> = emptyList(),
    val extendedLayer: ExtendedLayer = ExtendedLayer(),
    val father: Int = -1,
    val isCover: Int = 1,
    val notes: List<Note> = emptyList(),
    val zOrder: Int = 0,
    val attachUI: String? = null,
    val isGif: Boolean = false,

    // BPM configuration (supports both RPE and PGR formats)
    val bpmFactor: Double = 1.0,           // RPE: BPM factor for global BPMList
    val singleBPM: Double? = null,         // PGR: Single constant BPM for this line

    val rotateWithFather: Boolean = true
) {
    /**
     * Number of notes (including fake notes, excluding hold notes counted twice)
     */
    val numOfNotes: Int
        get() = notes.size

    /**
     * Whether this line has a parent
     */
    val hasParent: Boolean
        get() = father >= 0

    /**
     * Whether this line uses PGR-style single BPM
     */
    val usesSingleBPM: Boolean
        get() = singleBPM != null

    /**
     * Get BPM provider for this judge line
     * @param globalBPMList Global BPM list (used in RPE mode, ignored in PGR mode)
     * @return BPMProvider configured for this line's BPM mode
     */
    fun getBPMProvider(globalBPMList: BPMList?): BPMProvider {
        return if (singleBPM != null) {
            // PGR mode: use single constant BPM
            SingleBPMProvider(singleBPM)
        } else {
            // RPE mode: use global BPM list with bpmFactor
            requireNotNull(globalBPMList) {
                "Global BPMList is required for RPE-mode judge line (line with bpmFactor)"
            }
            GlobalBPMProvider(globalBPMList, bpmFactor)
        }
    }

    /**
     * Comprehensive state of the judge line at a specific beat
     */
    data class State(
        // Basic properties from EventLayer
        val centerX: Double,
        val centerY: Double,
        val rotation: Double,
        val alpha: Double,
        val noteSpeed: Double,

        // Extended properties from ExtendedLayer
        val color: RGB,
        val scaleX: Double,
        val scaleY: Double,
        val text: String,
        val font: String,

        // Line metadata
        val texture: String,
        val anchor: Anchor,
        val zOrder: Int,
        val isCover: Boolean,
        val isGif: Boolean
    ) {
        /**
         * Convert to simplified JudgeLineState for note calculations
         */
        fun toJudgeLineState(): JudgeLineState {
            return JudgeLineState(
                centerX = centerX,
                centerY = centerY,
                rotation = rotation,
                noteSpeed = noteSpeed
            )
        }
    }

    /**
     * Evaluate judge line state at a specific beat
     * NOTE: This does NOT apply parent line transformations
     * Use Chart.evaluateJudgeLineState() for parent-aware evaluation
     *
     * @param beat The beat to evaluate at
     * @return Judge line state with all properties evaluated
     */
    fun evaluateAtBeat(beat: Double): State {
        // Evaluate basic properties from all event layers
        // Later layers override earlier layers
        var baseProps = EventLayer.ResolvedProperties(
            moveX = 0.5,
            moveY = 0.5,
            alpha = 1.0,
            rotation = 0.0,
            noteSpeed = 1.0
        )

        for (layer in eventLayers) {
            val layerProps = layer.evaluateAtWithDefaults(
                beat = beat,
                defaultX = baseProps.moveX,
                defaultY = baseProps.moveY,
                defaultAlpha = baseProps.alpha,
                defaultRotation = baseProps.rotation,
                defaultSpeed = baseProps.noteSpeed
            )
            baseProps = layerProps
        }

        // Evaluate extended properties
        val extendedProps = extendedLayer.evaluateAtWithDefaults(beat)

        return State(
            centerX = baseProps.moveX,
            centerY = baseProps.moveY,
            rotation = baseProps.rotation,
            alpha = baseProps.alpha,
            noteSpeed = baseProps.noteSpeed,
            color = extendedProps.color,
            scaleX = extendedProps.scaleX,
            scaleY = extendedProps.scaleY,
            text = extendedProps.text,
            font = extendedProps.font,
            texture = texture,
            anchor = anchor,
            zOrder = zOrder,
            isCover = isCover == 1,
            isGif = isGif
        )
    }

    /**
     * Get all notes with their UUIDs
     */
    fun getNotesWithIds(): List<Pair<UUID, Note>> {
        return notes.map { it.id to it }
    }

    /**
     * Find a note by its UUID
     */
    fun getNoteById(id: UUID): Note? {
        return notes.find { it.id == id }
    }

    /**
     * Get the earliest beat where any event or note starts
     */
    fun getEarliestBeat(): Double? {
        val eventBeats = mutableListOf<Double>()

        eventLayers.forEach { layer ->
            layer.getEarliestBeat()?.let { eventBeats.add(it) }
        }

        extendedLayer.getEarliestBeat()?.let { eventBeats.add(it) }

        if (notes.isNotEmpty()) {
            eventBeats.add(notes.minOf { it.startTime.value })
        }

        return eventBeats.minOrNull()
    }

    /**
     * Get the latest beat where any event or note ends
     */
    fun getLatestBeat(): Double? {
        val eventBeats = mutableListOf<Double>()

        eventLayers.forEach { layer ->
            layer.getLatestBeat()?.let { eventBeats.add(it) }
        }

        extendedLayer.getLatestBeat()?.let { eventBeats.add(it) }

        if (notes.isNotEmpty()) {
            eventBeats.add(notes.maxOf { it.endTime.value })
        }

        return eventBeats.maxOrNull()
    }

    /**
     * Apply parent transformation to this line's state
     *
     * @param selfState This line's own state
     * @param parentState Parent line's state (null if no parent)
     * @return Transformed state with parent transformations applied
     */
    fun applyParentTransform(selfState: State, parentState: State?): State {
        if (parentState == null || !hasParent) {
            return selfState
        }

        // Apply position inheritance: (x,y) = (x_self, y_self) + (x_father, y_father)
        val finalX = selfState.centerX + parentState.centerX
        val finalY = selfState.centerY + parentState.centerY

        // Apply rotation inheritance if enabled
        val finalRotation = if (rotateWithFather) {
            selfState.rotation + parentState.rotation
        } else {
            selfState.rotation
        }

        return selfState.copy(
            centerX = finalX,
            centerY = finalY,
            rotation = finalRotation
        )
    }

    /**
     * Find a note by UUID in this line
     * @param noteUuid UUID of the note to find
     * @return Note if found, null otherwise
     */
    fun findNote(noteUuid: UUID): Note? {
        return notes.find { it.id == noteUuid }
    }

    /**
     * Compute note rendering information at a specific beat
     * This is a convenience method that evaluates the line state and calculates note position
     *
     * @param note The note to compute (must belong to this line)
     * @param currentBeat Current beat in the song
     * @param bpmProvider BPM provider for time conversions
     * @param parentState Parent line state (if this line has a parent)
     * @return NoteRenderInfo if note is visible, null otherwise
     */
    fun computeNoteAt(
        note: Note,
        currentBeat: Double,
        bpmProvider: BPMProvider,
        parentState: State? = null
    ): NoteRenderInfo? {
        // Evaluate own state at this beat
        val selfState = evaluateAtBeat(currentBeat)

        // Apply parent transformation if needed
        val finalState = applyParentTransform(selfState, parentState)

        // Calculate note render info
        return calculateNoteRenderInfo(
            note = note,
            currentBeat = currentBeat,
            judgeLineState = finalState.toJudgeLineState(),
            bpmProvider = bpmProvider
        )
    }

    /**
     * Compute note rendering information by UUID at a specific beat
     *
     * @param noteUuid UUID of the note to compute
     * @param currentBeat Current beat in the song
     * @param bpmProvider BPM provider for time conversions
     * @param parentState Parent line state (if this line has a parent)
     * @return NoteRenderInfo if note exists and is visible, null otherwise
     */
    fun computeNoteByUuid(
        noteUuid: UUID,
        currentBeat: Double,
        bpmProvider: BPMProvider,
        parentState: State? = null
    ): NoteRenderInfo? {
        val note = findNote(noteUuid) ?: return null
        return computeNoteAt(note, currentBeat, bpmProvider, parentState)
    }

    /**
     * Compute hold note rendering information at a specific beat
     *
     * @param note The hold note to compute (must belong to this line and be a hold note)
     * @param currentBeat Current beat in the song
     * @param bpmProvider BPM provider for time conversions
     * @param parentState Parent line state (if this line has a parent)
     * @return Pair of (head, tail) NoteRenderInfo if visible, null otherwise
     */
    fun computeHoldNoteAt(
        note: Note,
        currentBeat: Double,
        bpmProvider: BPMProvider,
        parentState: State? = null
    ): Pair<NoteRenderInfo, NoteRenderInfo>? {
        require(note.isHold) { "Note must be a hold note" }

        // Evaluate own state at this beat
        val selfState = evaluateAtBeat(currentBeat)

        // Apply parent transformation if needed
        val finalState = applyParentTransform(selfState, parentState)

        // Calculate hold note render info
        return calculateHoldNoteRenderInfo(
            note = note,
            currentBeat = currentBeat,
            judgeLineState = finalState.toJudgeLineState(),
            bpmProvider = bpmProvider
        )
    }
}
