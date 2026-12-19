package com.code.tama.tts.core.tardis.brain

import com.code.tama.tts.server.data.json.loaders.PersonalityDPLoader

    data class LearningParams(
        /** How far one experience moves a belief. */
        val learningRate: Float,
        /** Multiplier on learning from bad outcomes (trauma / sensitization). */
        val negativityBias: Float,
        /** Multiplier applied to evidence every DECAY_INTERVAL. Closer to 1 = slower forgetting. */
        val decayPerInterval: Float,
        /** Softmax temperature. Low = greedy, high = experimental. */
        val temperature: Float,
        /** Reward multiplier for anything involving the pilot. */
        val pilotRewardMult: Float,
        /** Score bonus for the action the pilot asked for. */
        val commandWeight: Float,
        /** Optimism bonus for actions with few trials. */
        val explorationBonus: Float,
        /** How much outcomes push mood around. */
        val moodReactivity: Float,
    ) {
        companion object {
            fun from(p: PersonalityDPLoader.TARDISPersonality) = LearningParams(
                learningRate = 0.05f + 0.20f * (0.5f * p.curiosity + 0.5f * (1f - p.stability)),
                negativityBias = 1.25f + 0.5f * (1f - p.stability),
                decayPerInterval = 0.95f + 0.045f * p.stability,
                temperature = 0.15f + 0.6f * (0.5f * p.curiosity + 0.5f * p.playfulness),
                pilotRewardMult = 1f + p.protectiveness,
                commandWeight = 0.5f + 2f * p.obedience,
                explorationBonus = 0.1f + 0.5f * p.curiosity,
                moodReactivity = 0.1f + 0.2f * (1f - p.stability),
            )
        }
    }