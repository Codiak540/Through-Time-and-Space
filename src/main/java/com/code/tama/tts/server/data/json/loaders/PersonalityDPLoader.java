/* (C) TAMA Studios 2026 */
package com.code.tama.tts.server.data.json.loaders;

import com.code.tama.triggerapi.data.AbstractDPLoaderGSON;
import com.code.tama.triggerapi.data.DatapackRegistry;
import com.code.tama.triggerapi.universal.UniversalCommon;
import com.code.tama.tts.core.tardis.brain.LearningParams;
import net.minecraft.resources.ResourceLocation;

import java.util.concurrent.atomic.AtomicReference;

public class PersonalityDPLoader extends AbstractDPLoaderGSON<PersonalityDPLoader.TARDISPersonality> {
	public static ResourceLocation ID = UniversalCommon.modRL("tardis/personality");

	public static TARDISPersonality getPersonality(String id) {
		AtomicReference<TARDISPersonality> toRet = new AtomicReference<>();
		DatapackRegistry.getLoader(ID).list.getList().forEach(m -> {
			if (((TARDISPersonality) m).id.equals(id))
				toRet.set((TARDISPersonality) m);
		});

		return toRet.get();
	}

	@Override
	public ResourceLocation id() {
		return ID;
	}

	@Override
	public Class<TARDISPersonality> GetClass() {
		return TARDISPersonality.class;
	}

	@Override
	public String dataPath() {
		return "tts/tardis/personality";
	}

	public record TARDISPersonality(float weight, float curiosity, float stability, float obedience, float playfulness,
	                                float protectiveness, float energy, String id) {

		public LearningParams params() {
			return LearningParams.Companion.from(this);
		}
	}
}
