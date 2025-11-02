package core.chart

import java.util.UUID

/**
 * Chart class representing a complete Phigros chart
 * Supports both RPE (global BPMList) and PGR (per-line BPM) formats
 */
data class Chart(
    val meta: ChartMeta,
    val judgeLines: List<JudgeLine> = emptyList(),
    val bpmList: BPMList? = null  // Optional: null for PGR charts with per-line BPM
) {
    /**
     * Cache for dependency-resolved judge line states
     * Key: (lineIndex, beat) -> State
     */
    private val stateCache = mutableMapOf<Pair<Int, Double>, JudgeLine.State>()

    /**
     * Evaluate a judge line's state at a specific beat
     * This method properly handles parent-child dependencies
     *
     * @param lineIndex Index of the judge line in the judgeLines list
     * @param beat The beat to evaluate at
     * @return Judge line state with all parent transformations applied
     * @throws IllegalArgumentException if lineIndex is invalid
     * @throws IllegalStateException if circular dependency is detected
     */
    fun evaluateJudgeLineState(lineIndex: Int, beat: Double): JudgeLine.State {
        require(lineIndex in judgeLines.indices) {
            "Invalid line index: $lineIndex (chart has ${judgeLines.size} lines)"
        }

        // Check cache first
        val cacheKey = lineIndex to beat
        stateCache[cacheKey]?.let { return it }

        // Track visited lines to detect circular dependencies
        val visited = mutableSetOf<Int>()
        val state = evaluateJudgeLineStateRecursive(lineIndex, beat, visited)

        // Cache the result
        stateCache[cacheKey] = state

        return state
    }

    /**
     * Recursive helper to evaluate judge line state with parent resolution
     */
    private fun evaluateJudgeLineStateRecursive(
        lineIndex: Int,
        beat: Double,
        visited: MutableSet<Int>
    ): JudgeLine.State {
        // Detect circular dependency
        if (lineIndex in visited) {
            throw IllegalStateException(
                "Circular dependency detected in judge line hierarchy at index $lineIndex"
            )
        }

        visited.add(lineIndex)

        val line = judgeLines[lineIndex]
        val selfState = line.evaluateAtBeat(beat)

        // If no parent, return self state
        if (!line.hasParent || line.father !in judgeLines.indices) {
            return selfState
        }

        // Recursively evaluate parent state
        val parentState = evaluateJudgeLineStateRecursive(line.father, beat, visited)

        // Apply parent transformation
        return line.applyParentTransform(selfState, parentState)
    }

    /**
     * Clear the state cache
     * Call this if you need to free memory or if the chart has been modified
     */
    fun clearStateCache() {
        stateCache.clear()
    }

    /**
     * Evaluate all judge lines at a specific beat
     * @param beat The beat to evaluate at
     * @return List of states for all judge lines (in same order as judgeLines)
     */
    fun evaluateAllJudgeLinesAt(beat: Double): List<JudgeLine.State> {
        return judgeLines.indices.map { evaluateJudgeLineState(it, beat) }
    }

    /**
     * Get all notes from all judge lines with their parent line index
     * @return List of (lineIndex, note) pairs
     */
    fun getAllNotes(): List<Pair<Int, Note>> {
        return judgeLines.flatMapIndexed { index, line ->
            line.notes.map { index to it }
        }
    }

    /**
     * Get all notes as a map of UUID to (lineIndex, note)
     * Useful for fast UUID-based lookups
     * @return Map of note UUID to (lineIndex, note) pair
     */
    fun getAllNotesMap(): Map<UUID, Pair<Int, Note>> {
        return buildMap {
            judgeLines.forEachIndexed { lineIndex, line ->
                line.notes.forEach { note ->
                    put(note.id, lineIndex to note)
                }
            }
        }
    }

    /**
     * Find a judge line by its UUID
     * @param lineUuid UUID of the judge line
     * @return Pair of (lineIndex, JudgeLine) if found, null otherwise
     */
    fun findLineByUuid(lineUuid: UUID): Pair<Int, JudgeLine>? {
        judgeLines.forEachIndexed { index, line ->
            if (line.id == lineUuid) {
                return index to line
            }
        }
        return null
    }

    /**
     * Find a note by its UUID across all judge lines
     * @param noteUuid UUID of the note
     * @return Triple of (lineIndex, JudgeLine, Note) if found, null otherwise
     */
    fun findNoteByUuid(noteUuid: UUID): Triple<Int, JudgeLine, Note>? {
        judgeLines.forEachIndexed { lineIndex, line ->
            val note = line.findNote(noteUuid)
            if (note != null) {
                return Triple(lineIndex, line, note)
            }
        }
        return null
    }

    /**
     * Get the earliest beat in the chart
     */
    fun getEarliestBeat(): Double? {
        val beats = mutableListOf<Double>()

        judgeLines.forEach { line ->
            line.getEarliestBeat()?.let { beats.add(it) }
        }

        return beats.minOrNull()
    }

    /**
     * Get the latest beat in the chart
     */
    fun getLatestBeat(): Double? {
        val beats = mutableListOf<Double>()

        judgeLines.forEach { line ->
            line.getLatestBeat()?.let { beats.add(it) }
        }

        return beats.maxOrNull()
    }

    /**
     * Get BPM provider for a specific judge line
     * @param lineIndex Index of the judge line
     * @return BPMProvider configured for that line
     */
    fun getBPMProviderForLine(lineIndex: Int): BPMProvider {
        require(lineIndex in judgeLines.indices) {
            "Invalid line index: $lineIndex"
        }
        return judgeLines[lineIndex].getBPMProvider(bpmList)
    }

    /**
     * Detect the chart format based on BPM configuration
     */
    val chartFormat: ChartFormat
        get() = when {
            bpmList != null && judgeLines.all { !it.usesSingleBPM } -> ChartFormat.RPE
            bpmList == null && judgeLines.all { it.usesSingleBPM } -> ChartFormat.PGR
            else -> ChartFormat.HYBRID
        }

    /**
     * Compute note rendering information by UUID at a specific beat
     * This is the most convenient method - just provide UUID and beat, everything else is automatic
     *
     * @param noteUuid UUID of the note to compute
     * @param beat Beat to evaluate at
     * @return NoteRenderInfo if note exists and is visible, null otherwise
     */
    fun computeNoteByUuid(noteUuid: UUID, beat: Double): NoteRenderInfo? {
        val (lineIndex, line, note) = findNoteByUuid(noteUuid) ?: return null

        // Get BPM provider for this line
        val bpmProvider = getBPMProviderForLine(lineIndex)

        // Get parent state if line has a parent
        val parentState = if (line.hasParent && line.father in judgeLines.indices) {
            evaluateJudgeLineState(line.father, beat)
        } else {
            null
        }

        // Let the line compute the note
        return line.computeNoteAt(note, beat, bpmProvider, parentState)
    }

    /**
     * Compute hold note rendering information by UUID at a specific beat
     *
     * @param noteUuid UUID of the hold note to compute
     * @param beat Beat to evaluate at
     * @return Pair of (head, tail) NoteRenderInfo if note exists and is visible, null otherwise
     */
    fun computeHoldNoteByUuid(noteUuid: UUID, beat: Double): Pair<NoteRenderInfo, NoteRenderInfo>? {
        val (lineIndex, line, note) = findNoteByUuid(noteUuid) ?: return null

        if (!note.isHold) {
            throw IllegalArgumentException("Note $noteUuid is not a hold note")
        }

        // Get BPM provider for this line
        val bpmProvider = getBPMProviderForLine(lineIndex)

        // Get parent state if line has a parent
        val parentState = if (line.hasParent && line.father in judgeLines.indices) {
            evaluateJudgeLineState(line.father, beat)
        } else {
            null
        }

        // Let the line compute the hold note
        return line.computeHoldNoteAt(note, beat, bpmProvider, parentState)
    }

    /**
     * Evaluate a judge line's state by UUID at a specific beat
     *
     * @param lineUuid UUID of the judge line
     * @param beat Beat to evaluate at
     * @return Judge line state with all parent transformations applied, null if line not found
     */
    fun evaluateJudgeLineByUuid(lineUuid: UUID, beat: Double): JudgeLine.State? {
        val (lineIndex, _) = findLineByUuid(lineUuid) ?: return null
        return evaluateJudgeLineState(lineIndex, beat)
    }

    /**
     * Compute all visible notes at a specific beat
     * Returns notes with their render information
     *
     * @param beat Beat to evaluate at
     * @return List of (noteUuid, NoteRenderInfo) pairs for all visible notes
     */
    fun computeAllVisibleNotesAt(beat: Double): List<Pair<UUID, NoteRenderInfo>> {
        return buildList {
            judgeLines.forEachIndexed { lineIndex, line ->
                val bpmProvider = getBPMProviderForLine(lineIndex)
                val lineState = evaluateJudgeLineState(lineIndex, beat)

                line.notes.forEach { note ->
                    val renderInfo = calculateNoteRenderInfo(
                        note,
                        beat,
                        lineState.toJudgeLineState(),
                        bpmProvider
                    )
                    if (renderInfo != null) {
                        add(note.id to renderInfo)
                    }
                }
            }
        }
    }

    /**
     * Validate the chart for structural issues
     * @return List of validation errors (empty if valid)
     */
    fun validate(): List<String> {
        val errors = mutableListOf<String>()

        // Check BPM configuration consistency
        val hasGlobalBPM = bpmList != null
        val hasSingleBPMLines = judgeLines.any { it.usesSingleBPM }
        val hasGlobalBPMLines = judgeLines.any { !it.usesSingleBPM }

        if (!hasGlobalBPM && hasGlobalBPMLines) {
            errors.add("Chart has lines using global BPM (bpmFactor) but no global BPMList is provided")
        }

        if (hasSingleBPMLines && hasGlobalBPMLines) {
            errors.add("Chart has mixed BPM modes (both single BPM and global BPM lines). This is allowed but may be unintentional.")
        }

        // Check for invalid parent references
        judgeLines.forEachIndexed { index, line ->
            if (line.hasParent) {
                if (line.father !in judgeLines.indices) {
                    errors.add("Line $index has invalid parent reference: ${line.father}")
                }
                if (line.father == index) {
                    errors.add("Line $index references itself as parent")
                }
            }
        }

        // Check for circular dependencies
        judgeLines.indices.forEach { index ->
            try {
                val visited = mutableSetOf<Int>()
                evaluateJudgeLineStateRecursive(index, 0.0, visited)
            } catch (e: IllegalStateException) {
                if (e.message?.contains("Circular dependency") == true) {
                    errors.add("Circular dependency detected starting at line $index")
                }
            }
        }

        return errors
    }

    /**
     * Chart format enumeration
     */
    enum class ChartFormat {
        RPE,    // Uses global BPMList with per-line bpmFactor
        PGR,    // Uses per-line single BPM
        HYBRID  // Mixed mode (both types of lines present)
    }
}
