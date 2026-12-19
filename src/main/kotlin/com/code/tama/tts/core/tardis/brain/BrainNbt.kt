package com.code.tama.tts.core.tardis.brain

import com.code.tama.tts.server.data.json.loaders.PersonalityDPLoader
import net.minecraft.nbt.CompoundTag
import net.minecraft.nbt.ListTag

object BrainNbt {
    private const val COMPOUND = 10 // Tag.TAG_COMPOUND

    private inline fun ListTag.each(block: (CompoundTag) -> Unit) {
        for (i in indices) block(getCompound(i))
    }

    private inline fun compoundList(build: ListTag.() -> Unit): ListTag = ListTag().apply(build)

    fun save(data: BrainData): CompoundTag {
        val tag = CompoundTag()
        tag.putFloat("mood", data.mood)
        tag.putLong("nextEventId", data.nextEventId)
        tag.putDouble("ticksObserved", data.ticksObserved)

        val p = data.personality
        tag.put("personality", CompoundTag().apply {
            putFloat("curiosity", p.curiosity); putFloat("energy", p.energy)
            putFloat("obedience", p.obedience); putFloat("playfulness", p.playfulness)
            putFloat("protectiveness", p.protectiveness); putFloat("stability", p.stability)
            putFloat("weight", p.weight)
            putString("id", p.id)
        })

        tag.put("memories", compoundList {
            for ((k, m) in data.memories) add(CompoundTag().apply {
                putString("k", k); putFloat("p", m.perceived); putInt("n", m.encounters); putLong("t", m.lastEncounter)
            })
        })
        tag.put("associations", compoundList {
            for (a in data.associations.values) add(CompoundTag().apply {
                putString("c", a.cause); putString("e", a.effect)
                putFloat("h", a.hits); putFloat("conf", a.confirmed); putFloat("inf", a.inferred)
                putLong("first", a.firstSeen); putLong("last", a.lastSeen); putLong("lhe", a.lastHitExposure)
            })
        })
        tag.put("causeStats", compoundList {
            for ((k, s) in data.causeStats) add(CompoundTag().apply {
                putString("k", k); putFloat("x", s.exposures); putLong("t", s.lastExposureTick)
            })
        })
        tag.put("effectCounts", compoundList {
            for ((k, v) in data.effectCounts) add(CompoundTag().apply { putString("k", k); putFloat("v", v) })
        })
        tag.put("prefs", compoundList {
            for ((k, v) in data.prefs) add(CompoundTag().apply {
                putString("k", k); putFloat("v", v.value); putInt("n", v.trials)
            })
        })
        return tag
    }

    fun load(tag: CompoundTag, data: BrainData) {
        data.clearLongTerm()
        if (tag.contains("mood")) data.mood = tag.getFloat("mood")
        if (tag.contains("nextEventId")) data.nextEventId = tag.getLong("nextEventId")
        data.ticksObserved = tag.getDouble("ticksObserved")

        if (tag.contains("personality")) {
            val c = tag.getCompound("personality")
            data.personality = PersonalityDPLoader.TARDISPersonality(
                c.getFloat("curiosity"), c.getFloat("energy"), c.getFloat("obedience"),
                c.getFloat("playfulness"), c.getFloat("protectiveness"), c.getFloat("stability"),
                c.getFloat("weight"), c.getString("id")
            )
        }

        tag.getList("memories", COMPOUND).each { c ->
            data.memories[c.getString("k")] = SubjectMemory().apply {
                perceived = c.getFloat("p"); encounters = c.getInt("n"); lastEncounter = c.getLong("t")
            }
        }
        tag.getList("associations", COMPOUND).each { c ->
            val a = Association(c.getString("c"), c.getString("e"), c.getLong("first")).apply {
                hits = c.getFloat("h"); confirmed = c.getFloat("conf"); inferred = c.getFloat("inf")
                lastSeen = c.getLong("last"); lastHitExposure = c.getLong("lhe")
            }
            data.associations[a.key] = a
        }
        tag.getList("causeStats", COMPOUND).each { c ->
            data.causeStats[c.getString("k")] = CauseStats().apply {
                exposures = c.getFloat("x"); lastExposureTick = c.getLong("t")
            }
        }
        tag.getList("effectCounts", COMPOUND).each { c -> data.effectCounts[c.getString("k")] = c.getFloat("v") }
        tag.getList("prefs", COMPOUND).each { c ->
            data.prefs[c.getString("k")] = ActionPreference().apply {
                value = c.getFloat("v"); trials = c.getInt("n")
            }
        }
    }
}