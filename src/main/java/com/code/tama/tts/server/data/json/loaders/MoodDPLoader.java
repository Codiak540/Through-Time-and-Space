/* (C) TAMA Studios 2026 */
package com.code.tama.tts.server.data.json.loaders;

import com.code.tama.triggerapi.data.AbstractDPLoaderGSON;
import com.code.tama.triggerapi.data.DatapackRegistry;
import com.code.tama.triggerapi.universal.UniversalCommon;
import net.minecraft.resources.ResourceLocation;

import java.util.concurrent.atomic.AtomicReference;

public class MoodDPLoader extends AbstractDPLoaderGSON<MoodDPLoader.TARDISMood> {
	public static ResourceLocation ID = UniversalCommon.modRL("tardis/mood");

	public static TARDISMood getMood(String id) {
		AtomicReference<TARDISMood> toRet = new AtomicReference<>();
		DatapackRegistry.getLoader(ID).list.getList().forEach(m -> {
			if (((TARDISMood) m).id.equals(id))
				toRet.set((TARDISMood) m);
		});

		return toRet.get();
	}

	@Override
	public ResourceLocation id() {
		return ID;
	}

	@Override
	public Class<TARDISMood> GetClass() {
		return TARDISMood.class;
	}

	@Override
	public String dataPath() {
		return "tts/tardis/mood";
	}

	public record TARDISMood(float base_weight, String id) {
	}
}
