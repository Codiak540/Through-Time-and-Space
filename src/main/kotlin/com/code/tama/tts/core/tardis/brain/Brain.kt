package com.code.tama.tts.core.tardis.brain

import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.pow
import kotlin.random.Random

/**
 * All the "thinking". Stateless: every function takes a BrainData.
 *
 * Call flow:
 *   observe(data, event)                       whenever something happens (returns stored event, use .id for causeId)
 *   tick(data, now)                            every ~20 ticks (resolves actions, decay, pruning)
 *   buildContext(...) -> decide(...)           when the TARDIS needs to pick an action
 */
object Brain {
    // ---- tuning knobs -------------------------------------------------------
    const val RECENT_WINDOW = 1200L        // ticks an event stays in the short-term buffer
    const val MAX_RECENT = 128
    const val INFER_WINDOW = 200L          // ticks: max gap for an inferred cause
    const val INFER_RADIUS = 24.0          // blocks: max distance for an inferred cause
    const val INFERRED_SCALE = 0.7f        // inferred evidence counts less than confirmed
    const val MIN_ATTRIBUTION = 0.15f
    const val MAX_CHAIN = 4
    const val EXPOSURE_COOLDOWN = 100L     // don't count "creeper nearby" every tick
    const val ACTION_WINDOW = 200L         // ticks after an action in which outcomes are credited to it
    const val ACTION_LR_MULT = 1.5f        // intervention: learn harder from things we actually did
    const val DECAY_INTERVAL = 2400L
    const val HABITUATION = 0.03f          // uneventful encounters slowly neutralize opinions
    const val MAX_ASSOCIATIONS = 256
    const val MAX_MEMORIES = 256
    const val MAX_PENDING = 16
    private const val MIN_BASE_TICKS = 6000.0

    // ---- observing ----------------------------------------------------------

    /** Feed an event in. Returns the stored copy (with an id) so you can chain [AiEvent.causeId]. */
    fun observe(data: BrainData, raw: AiEvent): AiEvent {
        val event = raw.copy(id = data.nextEventId++)
        val p = data.personality.params()

        if (event.type.isOutcome) learnFromOutcome(data, event, p)
        registerExposure(data, event, p)

        data.recent.addLast(event)
        while (data.recent.size > MAX_RECENT) data.recent.removeFirst()
        return event
    }

    private class Attribution(var weight: Float, var confirmed: Boolean, val subjectKey: String?)

    private fun learnFromOutcome(data: BrainData, event: AiEvent, p: LearningParams) {
        val effect = event.type.id
        val reward = event.type.reward
        val pilotMult = if (event.involvesPilot) p.pilotRewardMult else 1f

        data.effectCounts.merge(effect, 1f) { a, b -> a + b }

        // mood
        data.mood = (data.mood + reward * pilotMult * p.moodReactivity).coerceIn(0f, 1f)

        // credit pending actions (bad outcomes bite harder)
        val scaled = reward * pilotMult * (if (reward < 0f) p.negativityBias else 1f)
        for (pa in data.pending) {
            if (event.tick in pa.start..pa.expires && event.involves(pa.involvedKeys)) pa.reward += scaled
        }

        // who/what gets blamed
        val causes = attribute(data, event)
        for ((sig, a) in causes) {
            val assoc = data.associations.getOrPut(Association.key(sig, effect)) {
                Association(sig, effect, firstSeen = event.tick)
            }
            val stats = data.causeStats[sig]
            // one credit per exposure episode, so 3 damage ticks from one creeper != 3 hits
            if (stats != null && assoc.lastHitExposure == stats.lastExposureTick) continue
            assoc.lastHitExposure = stats?.lastExposureTick ?: -1L

            assoc.hits += a.weight
            if (a.confirmed) assoc.confirmed += a.weight else assoc.inferred += a.weight
            assoc.lastSeen = event.tick

            a.subjectKey?.let { updateMemory(data, it, reward, a.weight, event.involvesPilot, event.tick, p) }
        }

        // the outcome's own actor is directly responsible
        event.actorKey?.let { updateMemory(data, it, reward, 1f, event.involvesPilot, event.tick, p) }
    }

    /** Confirmed chain (causeId) first, then time/distance/relationship-weighted inference. */
    private fun attribute(data: BrainData, event: AiEvent): Map<String, Attribution> {
        val result = HashMap<String, Attribution>()
        val chainIds = HashSet<Long>()

        fun put(c: AiEvent, w: Float, confirmed: Boolean) {
            val existing = result[c.causeSignature]
            if (existing == null) result[c.causeSignature] = Attribution(w, confirmed, c.actorKey)
            else {
                if (w > existing.weight) existing.weight = w
                if (confirmed) existing.confirmed = true
            }
        }

        var cur = event.causeId
        var w = 1f
        var depth = 0
        while (cur != null && depth < MAX_CHAIN) {
            val parent = data.recent.firstOrNull { it.id == cur } ?: break
            chainIds += parent.id
            put(parent, w, true)
            cur = parent.causeId
            w *= 0.6f
            depth++
        }

        for (c in data.recent) {
            if (c.id in chainIds || c.type == event.type) continue
            val dt = event.tick - c.tick
            if (dt < 0 || dt > INFER_WINDOW) continue
            if (c.dimension != event.dimension) continue

            val timeW = 1f - dt.toFloat() / INFER_WINDOW
            val distW = (1.0 - c.distanceTo(event) / INFER_RADIUS).coerceAtLeast(0.0).toFloat()
            val relW = if (c.sharesKeyWith(event)) 1f else 0.6f
            val weight = timeW * distW * relW * INFERRED_SCALE
            if (weight >= MIN_ATTRIBUTION) put(c, weight, false)
        }
        return result
    }

    private fun registerExposure(data: BrainData, event: AiEvent, p: LearningParams) {
        val stats = data.causeStats.getOrPut(event.causeSignature) { CauseStats() }
        if (stats.exposures > 0f && event.tick - stats.lastExposureTick < EXPOSURE_COOLDOWN) return
        stats.exposures += 1f
        stats.lastExposureTick = event.tick

        // Habituation: it showed up and nothing happened (yet), so the fear fades a little.
        if (!event.type.isOutcome) {
            event.actorKey?.let { key ->
                val m = memoryFor(data, key)
                m.perceived *= (1f - HABITUATION)
                m.encounters++
                m.lastEncounter = event.tick
            }
        }
    }

    private fun memoryFor(data: BrainData, key: String) = data.memories.getOrPut(key) { SubjectMemory() }

    private fun updateMemory(
        data: BrainData, key: String, reward: Float, weight: Float,
        pilot: Boolean, tick: Long, p: LearningParams,
    ) {
        val m = memoryFor(data, key)
        val r = (reward * (if (pilot) p.pilotRewardMult else 1f)).coerceIn(-1f, 1f)
        val lr = (p.learningRate * weight * (if (r < 0f) p.negativityBias else 1f)).coerceAtMost(1f)
        m.perceived = (m.perceived + lr * (r - m.perceived)).coerceIn(-1f, 1f)
        m.encounters++
        m.lastEncounter = tick
    }

    // ---- prediction ---------------------------------------------------------

    /** Base rate of [effect] happening in a window *without* the cause we're testing. */
    private fun baseRate(data: BrainData, effect: String, excludeHits: Float): Float {
        val count = ((data.effectCounts[effect] ?: 0f) - excludeHits).coerceAtLeast(0f)
        val perTick = count / maxOf(data.ticksObserved, MIN_BASE_TICKS)
        return (1.0 - exp(-perTick * INFER_WINDOW)).toFloat()
    }

    /** Delta-P: P(effect | cause) - P(effect | no cause). 0 if the cause adds nothing. */
    fun strength(data: BrainData, a: Association): Float {
        val stats = data.causeStats[a.cause] ?: return 0f
        if (stats.exposures <= 0f) return 0f
        val pGiven = (a.hits / stats.exposures).coerceIn(0f, 1f)
        return (pGiven - baseRate(data, a.effect, a.hits)).coerceIn(0f, 1f)
    }

    fun predict(data: BrainData, trigger: AiEvent): List<Prediction> {
        val sig = trigger.causeSignature
        val conf = data.causeStats[sig]?.confidence ?: return emptyList()
        return data.associations.values
            .filter { it.cause == sig }
            .mapNotNull { a ->
                val s = strength(data, a)
                if (s < 0.05f) null
                else Prediction(
                    a.effect, s,
                    conf * (0.5f + 0.5f * a.confirmedFraction),
                    EventTypes[a.effect]?.reward ?: 0f,
                )
            }
            .sortedBy { it.expected }
    }

    fun buildContext(data: BrainData, trigger: AiEvent, flags: Set<String> = emptySet()): BrainContext {
        var worst = predict(data, trigger).minOfOrNull { it.expected } ?: 0f
        trigger.actorKey?.let { k ->
            val m = data.memories[k]
            if (m != null && m.confidence > 0.3f) worst = minOf(worst, m.perceived * m.confidence)
        }
        val threat = when {
            worst < -0.4f -> Threat.HIGH
            worst < -0.1f -> Threat.LOW
            else -> Threat.NONE
        }
        val involved = buildSet {
            add(Keys.SELF); add(Keys.PILOT)
            trigger.actorKey?.let(::add)
            trigger.targetKey?.let(::add)
        }
        return BrainContext(trigger.type.id, threat, flags, involved)
    }

    // ---- acting -------------------------------------------------------------

    /**
     * Pick an action. [available] is what the caller allows right now, so put your
     * vetoes/guardrails there (e.g. never offer LOCK_DOORS mid-flight).
     * [commanded] biases toward what the pilot asked for, scaled by obedience.
     * If a command must ALWAYS win, don't call this; just do the command.
     */
    fun decide(
        data: BrainData,
        now: Long,
        context: BrainContext,
        available: List<String>,
        commanded: String? = null,
        cooldowns: Map<String, Int> = emptyMap(),
        rng: Random = Random.Default,
    ): String {
        val p = data.personality.params()
        val pool = (available.filter { (data.cooldownUntil[it] ?: 0L) <= now } + Actions.NONE).distinct()

        val scores = pool.map { a ->
            val pref = data.prefs[prefKey(context.key, a)]
            var s = pref?.value ?: 0f
            s += p.explorationBonus / (1f + (pref?.trials ?: 0))
            if (a == commanded) s += p.commandWeight
            s
        }
        val chosen = pool[softmaxSample(scores, p.temperature, rng)]

        cooldowns[chosen]?.let { data.cooldownUntil[chosen] = now + it }
        if (data.pending.size < MAX_PENDING) {
            data.pending += PendingAction(chosen, context.key, now, now + ACTION_WINDOW, context.involved + Keys.SELF)
        }
        return chosen
    }

    private fun prefKey(contextKey: String, action: String) = "$contextKey#$action"

    private fun softmaxSample(scores: List<Float>, temperature: Float, rng: Random): Int {
        val max = scores.max()
        val weights = scores.map { exp(((it - max) / temperature).toDouble()) }
        var r = rng.nextDouble() * weights.sum()
        for (i in weights.indices) {
            r -= weights[i]
            if (r <= 0.0) return i
        }
        return weights.lastIndex
    }

    private fun resolvePending(data: BrainData, now: Long) {
        val p = data.personality.params()
        val it = data.pending.iterator()
        while (it.hasNext()) {
            val pa = it.next()
            if (now < pa.expires) continue
            val pref = data.prefs.getOrPut(prefKey(pa.contextKey, pa.action)) { ActionPreference() }
            val target = pa.reward.coerceIn(-1f, 1f)
            val lr = (p.learningRate * ACTION_LR_MULT).coerceAtMost(1f)
            pref.value += lr * (target - pref.value)
            pref.trials++
            it.remove()
        }
    }

    // ---- upkeep -------------------------------------------------------------

    /** Call every ~20 ticks with the level game time. */
    fun tick(data: BrainData, now: Long) {
        if (data.lastTick == 0L) data.lastTick = now
        if (data.lastDecay == 0L) data.lastDecay = now
        val dt = (now - data.lastTick).coerceAtLeast(0L)
        data.lastTick = now
        data.ticksObserved += dt

        resolvePending(data, now)

        while (data.recent.isNotEmpty() && now - data.recent.first().tick > RECENT_WINDOW) data.recent.removeFirst()

        data.mood += (0.5f - data.mood) * (1f - 0.9997f.pow(dt.toFloat()))

        if (now - data.lastDecay >= DECAY_INTERVAL) {
            decay(data)
            data.lastDecay = now
        }
    }

    private fun decay(data: BrainData) {
        val d = data.personality.params().decayPerInterval

        // decay evidence, not ratios, so strength stays put but confidence fades
        data.ticksObserved *= d
        data.effectCounts.replaceAll { _, v -> v * d }
        data.causeStats.values.forEach { it.exposures *= d }
        data.associations.values.forEach { it.hits *= d; it.confirmed *= d; it.inferred *= d }
        // well-worn memories (many encounters) fade more slowly
        data.memories.values.forEach { m -> m.perceived *= d.pow(1f / (1f + m.encounters / 25f)) }
        // learned action habits fade gently
        data.prefs.values.forEach { it.value *= d.pow(0.25f) }

        data.effectCounts.entries.removeIf { it.value < 0.05f }
        data.causeStats.entries.removeIf { it.value.exposures < 0.2f }
        data.associations.entries.removeIf { it.value.hits < 0.05f || it.value.cause !in data.causeStats }
        data.memories.entries.removeIf { abs(it.value.perceived) < 0.01f && it.value.encounters < 5 }

        trim(data.associations, MAX_ASSOCIATIONS) { it.hits }
        trim(data.memories, MAX_MEMORIES) { abs(it.perceived) * it.confidence }
    }

    private fun <V> trim(map: MutableMap<String, V>, max: Int, score: (V) -> Float) {
        if (map.size <= max) return
        map.entries.sortedBy { score(it.value) }.take(map.size - max).forEach { map.remove(it.key) }
    }

    // ---- debug --------------------------------------------------------------

    /** For a /tts brain dump command. */
    fun dump(data: BrainData): List<String> {
        val out = ArrayList<String>()
        out += "mood=%.2f  lr=%.3f  temp=%.2f".format(
            data.mood, data.personality.params().learningRate, data.personality.params().temperature,
        )
        out += "-- memories"
        data.memories.entries.sortedBy { it.value.perceived }.forEach { (k, m) ->
            out += "  %-32s perceived=%+.2f conf=%.2f n=%d".format(k, m.perceived, m.confidence, m.encounters)
        }
        out += "-- associations"
        data.associations.values.sortedByDescending { strength(data, it) }.forEach { a ->
            val s = data.causeStats[a.cause]
            out += "  %s => %s  dP=%.2f hits=%.1f/%.1f confirmed=%.0f%%".format(
                a.cause, a.effect, strength(data, a), a.hits, s?.exposures ?: 0f, a.confirmedFraction * 100,
            )
        }
        out += "-- action prefs"
        data.prefs.entries.sortedByDescending { it.value.value }.forEach { (k, v) ->
            out += "  %-50s value=%+.2f trials=%d".format(k, v.value, v.trials)
        }
        return out
    }
}