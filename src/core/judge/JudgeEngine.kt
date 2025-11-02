package core.judge

import core.chart.*
import java.util.UUID

/**
 * Score calculation mode
 */
enum class ScoreMode {
    /**
     * v1: sum(note_scores) * 0.9 + max_combo / total_notes * 1000000
     * Note score: 1000000 / note_counts * 1.0 for perfect, * 0.6 for good, * 0.0 for miss
     */
    V1,

    /**
     * v2: sum(note_scores) only, no combo bonus
     * Note score: 1000000 / note_counts * 1.0 for perfect, * 0.6 for good, * 0.0 for miss
     */
    V2
}

/**
 * Result of a note judgment
 *
 * @param noteId UUID of the judged note
 * @param judgment Judgment type (Perfect/Good/Miss)
 * @param deltaMs Timing delta in milliseconds (positive = late, negative = early)
 * @param score Score contribution from this judgment
 * @param isMultiHit Whether this was a multi-hit (multiple inputs on same note)
 * @param isFake Whether this note is fake (visual only)
 */
data class JudgeResult(
    val noteId: UUID,
    val judgment: JudgmentType,
    val deltaMs: Double,
    val score: Int,
    val isMultiHit: Boolean = false,
    val isFake: Boolean = false
) {
    /**
     * Whether this judgment was successful (not a miss)
     */
    val isSuccess: Boolean
        get() = judgment.isHit

    /**
     * Whether this judgment was early (negative delta)
     */
    val isEarly: Boolean
        get() = deltaMs < 0.0

    /**
     * Whether this judgment was late (positive delta)
     */
    val isLate: Boolean
        get() = deltaMs > 0.0
}

/**
 * State of a hold note being judged
 */
private data class HoldNoteState(
    val note: Note,
    val lineIndex: Int,
    val pressJudgment: JudgmentType?,  // null = not pressed yet
    val isHolding: Boolean,            // Currently holding
    val releaseJudgment: JudgmentType? // null = not released yet
) {
    val isComplete: Boolean
        get() = pressJudgment != null && releaseJudgment != null
}

/**
 * Statistics tracking for the judge engine
 */
data class JudgeStatistics(
    var perfectCount: Int = 0,
    var goodCount: Int = 0,
    var missCount: Int = 0,
    var currentCombo: Int = 0,
    var maxCombo: Int = 0,
    var currentScore: Int = 0
) {
    /**
     * Total number of judgments
     */
    val totalJudgments: Int
        get() = perfectCount + goodCount + missCount

    /**
     * Accuracy percentage (0.0 - 1.0)
     */
    val accuracy: Double
        get() {
            if (totalJudgments == 0) return 1.0
            return (perfectCount + goodCount).toDouble() / totalJudgments
        }

    /**
     * Perfect accuracy percentage (0.0 - 1.0)
     */
    val perfectAccuracy: Double
        get() {
            if (totalJudgments == 0) return 1.0
            return perfectCount.toDouble() / totalJudgments
        }
}

/**
 * Judge engine for hit detection and scoring
 *
 * Responsibilities:
 * - Detect note hits within timing windows
 * - Calculate judgment (Perfect/Good/Miss)
 * - Track combo and score
 * - Handle hold notes with separate press/release judgments
 * - Prevent multi-hit on same note
 * - Auto-miss notes that pass without input
 *
 * @param chart The chart being judged
 * @param timingWindow Timing window configuration
 * @param holdTimingWindow Hold note timing window configuration
 * @param maxScore Maximum achievable score (default: 1,000,000)
 * @param scoreMode Score calculation mode (V1 with combo bonus, or V2 without)
 */
class JudgeEngine(
    private val chart: Chart,
    private val timingWindow: TimingWindow = TimingWindow.DEFAULT,
    private val holdTimingWindow: HoldTimingWindow = HoldTimingWindow.DEFAULT,
    private val maxScore: Int = 1_000_000,
    private val scoreMode: ScoreMode = ScoreMode.V2
) {
    /**
     * Statistics for the current play session
     */
    val statistics = JudgeStatistics()

    /**
     * Callback invoked when a judgment occurs
     * Used by overlays to display judgment feedback
     */
    var onJudgment: ((JudgeResult) -> Unit)? = null

    /**
     * Set of note IDs that have been judged (prevents multi-hit)
     */
    private val judgedNotes = mutableSetOf<UUID>()

    /**
     * Map of hold notes currently being held
     * Key: Note UUID, Value: HoldNoteState
     */
    private val activeHolds = mutableMapOf<UUID, HoldNoteState>()

    /**
     * List of all judgments made (for replay/analysis)
     */
    private val judgmentHistory = mutableListOf<JudgeResult>()

    /**
     * Total number of judgable notes in the chart (excluding fake notes)
     */
    private val totalJudgableNotes: Int by lazy {
        var count = 0
        chart.getAllNotes().forEach { (_, note) ->
            if (!note.isFakeNote) {
                count++ // Count note head
                if (note.isHold) {
                    count++ // Count hold tail separately
                }
            }
        }
        count
    }

    /**
     * Score per judgable note
     */
    private val scorePerNote: Int by lazy {
        if (totalJudgableNotes > 0) maxScore / totalJudgableNotes else 0
    }

    init {
        require(maxScore > 0) { "Max score must be positive" }
    }

    /**
     * Check for note hit at a specific input position and time
     *
     * @param inputX Input X position (normalized 0.0-1.0)
     * @param inputY Input Y position (normalized 0.0-1.0)
     * @param inputTimeMs Current time in milliseconds
     * @param currentBeat Current beat in the song
     * @return JudgeResult if a note was hit, null otherwise
     */
    fun checkHit(
        inputX: Double,
        inputY: Double,
        inputTimeMs: Double,
        currentBeat: Double
    ): JudgeResult? {
        // Find the closest hittable note within timing window
        var closestNote: Pair<Int, Note>? = null
        var closestDelta = Double.MAX_VALUE

        chart.getAllNotes().forEach { (lineIndex, note) ->
            // Skip if already judged
            if (note.id in judgedNotes) return@forEach

            // Skip fake notes for hit detection
            if (note.isFakeNote) return@forEach

            // Skip hold notes (handled separately)
            if (note.isHold && note.id !in activeHolds) {
                // Hold notes need separate press handling
                return@forEach
            }

            // Get note timing
            val bpmProvider = chart.getBPMProviderForLine(lineIndex)
            val noteTimeMs = bpmProvider.beat2sec(note.startTime.value) * 1000.0
            val deltaMs = inputTimeMs - noteTimeMs

            // Check if within hit window
            if (!timingWindow.isWithinHitWindow(deltaMs)) return@forEach

            // Get note position
            val lineState = chart.evaluateJudgeLineState(lineIndex, currentBeat)
            val noteInfo = calculateNoteRenderInfo(
                note,
                currentBeat,
                lineState.toJudgeLineState(),
                bpmProvider
            ) ?: return@forEach

            // Check if input position is close to note position
            val distance = calculateDistance(inputX, inputY, noteInfo.position.x, noteInfo.position.y)
            if (distance > 0.1) return@forEach // Hit radius threshold

            // Update closest note
            val absDelta = kotlin.math.abs(deltaMs)
            if (absDelta < closestDelta) {
                closestDelta = absDelta
                closestNote = lineIndex to note
            }
        }

        // No note hit
        if (closestNote == null) return null

        val (lineIndex, note) = closestNote!!
        val bpmProvider = chart.getBPMProviderForLine(lineIndex)
        val noteTimeMs = bpmProvider.beat2sec(note.startTime.value) * 1000.0
        val deltaMs = inputTimeMs - noteTimeMs

        // Judge the note
        return judgeNote(note, deltaMs, isFake = note.isFakeNote)
    }

    /**
     * Press a hold note (start holding)
     *
     * @param inputX Input X position
     * @param inputY Input Y position
     * @param inputTimeMs Current time in milliseconds
     * @param currentBeat Current beat in the song
     * @return JudgeResult if a hold note was pressed, null otherwise
     */
    fun pressHold(
        inputX: Double,
        inputY: Double,
        inputTimeMs: Double,
        currentBeat: Double
    ): JudgeResult? {
        // Find closest hold note to press
        var closestNote: Pair<Int, Note>? = null
        var closestDelta = Double.MAX_VALUE

        chart.getAllNotes().forEach { (lineIndex, note) ->
            // Only check hold notes
            if (!note.isHold) return@forEach

            // Skip if already pressed
            if (note.id in activeHolds) return@forEach

            // Skip if already fully judged
            if (note.id in judgedNotes) return@forEach

            // Skip fake notes
            if (note.isFakeNote) return@forEach

            // Get note timing
            val bpmProvider = chart.getBPMProviderForLine(lineIndex)
            val noteTimeMs = bpmProvider.beat2sec(note.startTime.value) * 1000.0
            val deltaMs = inputTimeMs - noteTimeMs

            // Check if within press window
            if (!holdTimingWindow.pressWindow.isWithinHitWindow(deltaMs)) return@forEach

            // Get note position
            val lineState = chart.evaluateJudgeLineState(lineIndex, currentBeat)
            val noteInfo = calculateNoteRenderInfo(
                note,
                currentBeat,
                lineState.toJudgeLineState(),
                bpmProvider
            ) ?: return@forEach

            // Check if input position is close to note
            val distance = calculateDistance(inputX, inputY, noteInfo.position.x, noteInfo.position.y)
            if (distance > 0.1) return@forEach

            // Update closest
            val absDelta = kotlin.math.abs(deltaMs)
            if (absDelta < closestDelta) {
                closestDelta = absDelta
                closestNote = lineIndex to note
            }
        }

        if (closestNote == null) return null

        val (lineIndex, note) = closestNote!!
        val bpmProvider = chart.getBPMProviderForLine(lineIndex)
        val noteTimeMs = bpmProvider.beat2sec(note.startTime.value) * 1000.0
        val deltaMs = inputTimeMs - noteTimeMs

        // Judge the press
        val pressJudgment = holdTimingWindow.pressWindow.judge(deltaMs)

        // Add to active holds
        activeHolds[note.id] = HoldNoteState(
            note = note,
            lineIndex = lineIndex,
            pressJudgment = pressJudgment,
            isHolding = true,
            releaseJudgment = null
        )

        // Calculate score for press
        val score = calculateScore(pressJudgment, note.isFakeNote)

        // Update statistics (press counts as half the hold)
        updateStatistics(pressJudgment, score / 2)

        return JudgeResult(
            noteId = note.id,
            judgment = pressJudgment,
            deltaMs = deltaMs,
            score = score / 2,
            isMultiHit = false,
            isFake = note.isFakeNote
        ).also {
            if (!note.isFakeNote) {
                judgmentHistory.add(it)
                onJudgment?.invoke(it)
            }
        }
    }

    /**
     * Release a hold note (stop holding)
     *
     * @param noteId UUID of the hold note to release
     * @param inputTimeMs Current time in milliseconds
     * @return JudgeResult for the release, null if note not being held
     */
    fun releaseHold(noteId: UUID, inputTimeMs: Double): JudgeResult? {
        val holdState = activeHolds[noteId] ?: return null
        val note = holdState.note

        // Calculate release timing
        val bpmProvider = chart.getBPMProviderForLine(holdState.lineIndex)
        val releaseTimeMs = bpmProvider.beat2sec(note.endTime.value) * 1000.0
        val deltaMs = inputTimeMs - releaseTimeMs

        // Judge the release
        val releaseJudgment = holdTimingWindow.releaseWindow.judge(deltaMs)

        // Calculate score for release
        val score = calculateScore(releaseJudgment, note.isFakeNote)

        // Update hold state
        activeHolds[noteId] = holdState.copy(
            isHolding = false,
            releaseJudgment = releaseJudgment
        )

        // Mark as fully judged
        judgedNotes.add(noteId)
        activeHolds.remove(noteId)

        // Update statistics (release is the other half)
        updateStatistics(releaseJudgment, score / 2)

        return JudgeResult(
            noteId = note.id,
            judgment = releaseJudgment,
            deltaMs = deltaMs,
            score = score / 2,
            isMultiHit = false,
            isFake = note.isFakeNote
        ).also {
            if (!note.isFakeNote) {
                judgmentHistory.add(it)
                onJudgment?.invoke(it)
            }
        }
    }

    /**
     * Update game state (auto-miss notes that passed without input)
     *
     * @param currentTimeMs Current time in milliseconds
     */
    fun update(currentTimeMs: Double) {
        // Check for missed notes
        chart.getAllNotes().forEach { (lineIndex, note) ->
            // Skip already judged notes
            if (note.id in judgedNotes) return@forEach

            // Skip fake notes
            if (note.isFakeNote) return@forEach

            // Get note timing
            val bpmProvider = chart.getBPMProviderForLine(lineIndex)
            val noteTimeMs = bpmProvider.beat2sec(note.startTime.value) * 1000.0
            val deltaMs = currentTimeMs - noteTimeMs

            // Check if note passed without hit
            if (deltaMs > timingWindow.maxWindow) {
                // Auto-miss for regular notes
                if (!note.isHold) {
                    val result = judgeNote(note, deltaMs, isFake = false)
                    // Judgment already recorded in judgeNote
                }
            }
        }

        // Check for missed hold releases
        val missedHolds = activeHolds.filter { (_, holdState) ->
            val bpmProvider = chart.getBPMProviderForLine(holdState.lineIndex)
            val releaseTimeMs = bpmProvider.beat2sec(holdState.note.endTime.value) * 1000.0
            val deltaMs = currentTimeMs - releaseTimeMs
            deltaMs > holdTimingWindow.releaseWindow.maxWindow
        }

        missedHolds.forEach { (noteId, holdState) ->
            // Auto-miss the release
            val result = JudgeResult(
                noteId = noteId,
                judgment = JudgmentType.MISS,
                deltaMs = currentTimeMs - chart.getBPMProviderForLine(holdState.lineIndex)
                    .beat2sec(holdState.note.endTime.value) * 1000.0,
                score = 0,
                isMultiHit = false,
                isFake = false
            )

            updateStatistics(JudgmentType.MISS, 0)
            judgedNotes.add(noteId)
            activeHolds.remove(noteId)
            judgmentHistory.add(result)
        }
    }

    /**
     * Judge a note with given timing delta
     *
     * @param note The note to judge
     * @param deltaMs Timing delta in milliseconds
     * @param isFake Whether this is a fake note
     * @return JudgeResult
     */
    private fun judgeNote(note: Note, deltaMs: Double, isFake: Boolean): JudgeResult {
        // Check for multi-hit
        val isMultiHit = note.id in judgedNotes

        // Mark as judged
        judgedNotes.add(note.id)

        // Determine judgment
        val judgment = timingWindow.judge(deltaMs)

        // Calculate score
        val score = if (isMultiHit) 0 else calculateScore(judgment, isFake)

        // Update statistics
        if (!isMultiHit && !isFake) {
            updateStatistics(judgment, score)
        }

        // Create result
        val result = JudgeResult(
            noteId = note.id,
            judgment = judgment,
            deltaMs = deltaMs,
            score = score,
            isMultiHit = isMultiHit,
            isFake = isFake
        )

        // Record in history and invoke callback
        if (!isFake && !isMultiHit) {
            judgmentHistory.add(result)
            onJudgment?.invoke(result)
        }

        return result
    }

    /**
     * Calculate score contribution for a judgment
     *
     * @param judgment Judgment type
     * @param isFake Whether this is a fake note
     * @return Score contribution (note score only, combo bonus applied separately)
     */
    private fun calculateScore(judgment: JudgmentType, isFake: Boolean): Int {
        if (isFake) return 0

        return when (judgment) {
            JudgmentType.PERFECT -> scorePerNote
            JudgmentType.GOOD -> (scorePerNote * 0.6).toInt()  // 60% score for Good
            JudgmentType.MISS -> 0
        }
    }

    /**
     * Calculate final score based on score mode
     * @return Final score with mode-specific calculation
     */
    fun calculateFinalScore(): Int {
        return when (scoreMode) {
            ScoreMode.V1 -> {
                // v1: sum(note_scores) * 0.9 + max_combo / total_notes * 1000000
                val noteScore = (statistics.currentScore * 0.9).toInt()
                val comboBonus = if (totalJudgableNotes > 0) {
                    ((statistics.maxCombo.toDouble() / totalJudgableNotes) * maxScore).toInt()
                } else {
                    0
                }
                noteScore + comboBonus
            }
            ScoreMode.V2 -> {
                // v2: sum(note_scores) only
                statistics.currentScore
            }
        }
    }

    /**
     * Update statistics with a new judgment
     *
     * @param judgment Judgment type
     * @param score Score contribution
     */
    private fun updateStatistics(judgment: JudgmentType, score: Int) {
        // Update counts
        when (judgment) {
            JudgmentType.PERFECT -> statistics.perfectCount++
            JudgmentType.GOOD -> statistics.goodCount++
            JudgmentType.MISS -> statistics.missCount++
        }

        // Update combo
        if (judgment.breaksCombo) {
            statistics.currentCombo = 0
        } else {
            statistics.currentCombo++
            if (statistics.currentCombo > statistics.maxCombo) {
                statistics.maxCombo = statistics.currentCombo
            }
        }

        // Update score
        statistics.currentScore += score
    }

    /**
     * Calculate distance between two points
     */
    private fun calculateDistance(x1: Double, y1: Double, x2: Double, y2: Double): Double {
        val dx = x2 - x1
        val dy = y2 - y1
        return kotlin.math.sqrt(dx * dx + dy * dy)
    }

    /**
     * Get all judgment results
     */
    fun getJudgmentHistory(): List<JudgeResult> = judgmentHistory.toList()

    /**
     * Reset the judge engine to initial state
     */
    fun reset() {
        statistics.perfectCount = 0
        statistics.goodCount = 0
        statistics.missCount = 0
        statistics.currentCombo = 0
        statistics.maxCombo = 0
        statistics.currentScore = 0
        judgedNotes.clear()
        activeHolds.clear()
        judgmentHistory.clear()
    }

    /**
     * Get final grade based on accuracy
     */
    fun getGrade(): String {
        val finalScore = calculateFinalScore()
        val scoreRatio = finalScore.toDouble() / maxScore

        return when {
            scoreRatio >= 1.0 -> "φ"        // Perfect (100%)
            scoreRatio >= 0.95 -> "S"       // S rank (95%+)
            scoreRatio >= 0.90 -> "A"       // A rank (90%+)
            scoreRatio >= 0.80 -> "B"       // B rank (80%+)
            scoreRatio >= 0.70 -> "C"       // C rank (70%+)
            else -> "F"                      // Failed (<70%)
        }
    }
}
