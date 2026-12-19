package com.code.tama.tts.core.tardis.brain

import com.code.tama.tts.server.data.json.loaders.PersonalityDPLoader

/*
 * ---- Capability wiring (sketch) ---------------------------------------------
 *
 * class TardisBrainCap : INBTSerializable<CompoundTag> {
 *     val brain = BrainData(Personality(curiosity = 0.65f, playfulness = 0.95f, stability = 0.2f))
 *     override fun serializeNBT() = BrainNbt.save(brain)
 *     override fun deserializeNBT(nbt: CompoundTag) = BrainNbt.load(nbt, brain)
 * }
 *
 * // every 20 ticks, server side:
 * Brain.tick(cap.brain, level.gameTime)
 *
 * // when a creeper enters perception range (sampled, not every tick):
 * val e = Brain.observe(cap.brain, AiEvent(
 *     EventTypes.ENTERED_RANGE, level.gameTime,
 *     actorKey = "minecraft:creeper", dimension = level.dimension().location().toString(),
 *     x = creeper.x, y = creeper.y, z = creeper.z,
 * ))
 * val ctx = Brain.buildContext(cap.brain, e, flags = setOf("pilot_inside"))
 * val action = Brain.decide(
 *     cap.brain, level.gameTime, ctx,
 *     available = listOf(Actions.CLOSE_DOOR, Actions.WARN_PILOT, Actions.MOVE_AWAY), // guardrails go here
 *     cooldowns = mapOf(Actions.MOVE_AWAY to 400),
 * )
 * // then execute `action`
 */

/** Sanity scenario: 10 creeper approaches, 8 end in an explosion. Prints what the brain learned. */
fun creeperScenario() {
    val brain = BrainData(PersonalityDPLoader.getPersonality("tts:explorer"))
    val dim = "minecraft:overworld"
    var t = 1000L

    repeat(10) { i ->
        val near = Brain.observe(
            brain,
            AiEvent(EventTypes.ENTERED_RANGE, t, actorKey = "minecraft:creeper", dimension = dim, x = 5.0),
        )
        if (i < 8) {
            val boom = Brain.observe(
                brain,
                AiEvent(EventTypes.EXPLODED, t + 40, actorKey = "minecraft:creeper", dimension = dim, x = 2.0, causeId = near.id),
            )
            Brain.observe(
                brain,
                AiEvent(
                    EventTypes.TARDIS_DAMAGED, t + 41,
                    actorKey = "minecraft:creeper", targetKey = Keys.SELF,
                    dimension = dim, causeId = boom.id,
                ),
            )
        }
        t += 1000
        Brain.tick(brain, t)
    }

    // A player walking by 200 times with no damage should NOT become a suspect (exposures grow, hits don't).
    repeat(200) {
        Brain.observe(brain, AiEvent(EventTypes.ENTERED_RANGE, t, actorKey = "player:test", dimension = dim))
        t += 150
    }
    Brain.tick(brain, t)

    Brain.dump(brain).forEach(::println)
}