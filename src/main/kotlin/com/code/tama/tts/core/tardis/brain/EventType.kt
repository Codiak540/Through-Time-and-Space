package com.code.tama.tts.core.tardis.brain

import kotlin.math.sqrt

/**
 * An event type. If [reward] != 0 it's an OUTCOME: something the brain learns
 * from and can be blamed on causes. Reward 0 = ordinary event (can only be a cause).
 */
class EventType(val id: String, val reward: Float = 0f) {
    val isOutcome: Boolean get() = reward != 0f
    override fun toString() = id
}

object EventTypes {
    private val registry = HashMap<String, EventType>()

    fun register(id: String, reward: Float = 0f): EventType =
        registry.getOrPut(id) { EventType(id, reward) }

    operator fun get(id: String): EventType? = registry[id]

    // Plain events (possible causes)
    val ENTERED_RANGE = register("tts:entered_range")
    val ATTACKED = register("tts:attacked")
    val EXPLODED = register("tts:exploded")
    val DOOR_OPENED = register("tts:door_opened")
    val DOOR_CLOSED = register("tts:door_closed")
    val DEMATERIALIZED = register("tts:dematerialized")
    val REMATERIALIZED = register("tts:rematerialized")
    // When landed in a spot considered "dangerous"
    val PARKED_UNSAFE = register("tts:parked_unsafe")


    // Outcomes (things worth learning from)
    val TARDIS_DAMAGED = register("tts:tardis_damaged", -1.0f)
    val PILOT_HURT = register("tts:pilot_hurt", -1.0f)
    val PILOT_ENTERED = register("tts:pilot_entered", 0.2f)
    val FLIGHT_SUCCESS = register("tts:flight_success", 0.5f)
    val PILOT_PRAISE = register("tts:pilot_praise", 0.4f)
}

/** Well-known subject keys. */
object Keys {
    const val SELF = "tardis"
    const val PILOT = "pilot"
}

/** Well-known action ids. Add your own; they're just strings. */
object Actions {
    const val NONE = "tts:none"
    const val OPEN_DOOR = "tts:open_door"
    const val CLOSE_DOOR = "tts:close_door"
    const val LOCK_DOORS = "tts:lock_doors"
    const val WARN_PILOT = "tts:warn_pilot"
    const val MOVE_AWAY = "tts:move_away"
    const val INVESTIGATE = "tts:investigate"
}

/**
 * actorKey / targetKey are "subject keys": entity type id for mobs
 * ("minecraft:creeper"), "player:<uuid>" for players, Keys.SELF for the TARDIS.
 * Leave [id] = 0; Brain.observe() assigns it and returns the stored copy so you
 * can chain causeId off it.
 */
data class AiEvent(
    val type: EventType,
    val tick: Long,
    val actorKey: String? = null,
    val targetKey: String? = null,
    val dimension: String = "",
    val x: Double = 0.0,
    val y: Double = 0.0,
    val z: Double = 0.0,
    val causeId: Long? = null,
    val involvesPilot: Boolean = false,
    val id: Long = 0L,
) {
    /** What we learn associations about: event type + who did it. */
    val causeSignature: String get() = if (actorKey != null) "${type.id}|$actorKey" else type.id

    fun distanceTo(o: AiEvent): Double {
        val dx = x - o.x; val dy = y - o.y; val dz = z - o.z
        return sqrt(dx * dx + dy * dy + dz * dz)
    }

    fun sharesKeyWith(o: AiEvent): Boolean =
        (actorKey != null && (actorKey == o.actorKey || actorKey == o.targetKey)) ||
            (targetKey != null && (targetKey == o.actorKey || targetKey == o.targetKey)) ||
            (involvesPilot && o.involvesPilot)

    fun involves(keys: Set<String>): Boolean =
        (actorKey != null && actorKey in keys) ||
            (targetKey != null && targetKey in keys) ||
            (involvesPilot && Keys.PILOT in keys)
}