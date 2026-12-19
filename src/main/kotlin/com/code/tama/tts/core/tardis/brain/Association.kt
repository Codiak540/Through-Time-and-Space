package com.code.tama.tts.core.tardis.brain

import com.code.tama.tts.server.data.json.loaders.PersonalityDPLoader

/** "Cause -> effect" belief. hits/confirmed/inferred are decayed floats, not raw counts. */
class Association(val cause: String, val effect: String, var firstSeen: Long = 0L) {
    var hits = 0f
    var confirmed = 0f
    var inferred = 0f
    var lastSeen = 0L

    /** lastExposureTick of the cause when we last credited a hit (one hit per exposure episode). */
    var lastHitExposure = -1L

    val confirmedFraction: Float
        get() {
            val t = confirmed + inferred
            return if (t <= 0f) 0f else confirmed / t
        }

    val key: String get() = key(cause, effect)

    companion object {
        fun key(cause: String, effect: String) = "$cause=>$effect"
    }
}

/** How many times a cause signature has happened (the denominator for hits). */
class CauseStats {
    var exposures = 0f
    var lastExposureTick = -1_000_000L
    val confidence: Float get() = exposures / (exposures + 3f)
}

/** Running opinion of a subject: -1 dangerous .. 0 unknown .. +1 trusted. */
class SubjectMemory {
    var perceived = 0f
    var encounters = 0
    var lastEncounter = 0L
    val confidence: Float get() = encounters / (encounters + 4f)
}

class ActionPreference {
    var value = 0f
    var trials = 0
}

/** An action we took that's still collecting consequences. */
class PendingAction(
    val action: String,
    val contextKey: String,
    val start: Long,
    val expires: Long,
    val involvedKeys: Set<String>,
) {
    var reward = 0f
}

enum class Threat { NONE, LOW, HIGH }

/** Small, discretized description of the situation. Keep this SMALL so prefs get enough trials. */
class BrainContext(
    val trigger: String,
    val threat: Threat = Threat.NONE,
    val flags: Set<String> = emptySet(),
    /** Entities whose outcomes get credited to the chosen action. Not part of [key]. */
    val involved: Set<String> = emptySet(),
) {
    val key: String get() = "$trigger|$threat|${flags.sorted().joinToString(",")}"
}

class Prediction(val effect: String, val probability: Float, val confidence: Float, val reward: Float) {
    /** Expected reward, confidence-weighted. Negative = expect something bad. */
    val expected: Float get() = probability * confidence * reward
}

/**
 * Everything one entity "knows"
 */
class BrainData(var personality: PersonalityDPLoader.TARDISPersonality = PersonalityDPLoader.getPersonality("tts:explorer")) {
    var mood = 0.5f
    var nextEventId = 1L

    var lastTick = 0L
    var lastDecay = 0L
    /** Total ticks observed, decayed alongside effectCounts so base rates stay meaningful. */
    var ticksObserved = 0.0

    // short-term (transient)
    val recent = ArrayDeque<AiEvent>()
    val pending = ArrayList<PendingAction>()
    val cooldownUntil = HashMap<String, Long>()

    // long-term (persisted)
    val memories = HashMap<String, SubjectMemory>()
    val associations = HashMap<String, Association>()
    val causeStats = HashMap<String, CauseStats>()
    val effectCounts = HashMap<String, Float>()
    val prefs = HashMap<String, ActionPreference>()

    fun clearLongTerm() {
        memories.clear(); associations.clear(); causeStats.clear(); effectCounts.clear(); prefs.clear()
    }
}