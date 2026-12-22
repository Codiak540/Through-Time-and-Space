/* (C) TAMA Studios 2025 */
package com.code.tama.tts.server.sonic;

import com.code.tama.tts.core.registries.forge.TTSItems;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;

/**
 * Handles opening rifts
 */
public class SonicCrackMode extends SonicMode {
	public Item getIcon() {
		return TTSItems.PURIFIED_ZEITON.asItem();
	}

	public String getName() {
		return "crack_detector";
	}

	private BlockPos cachedPos, targetedRiftPos;
	boolean isTargetingRift = false;

	public void onUse(UseOnContext context) {
		if (context.getHand().equals(InteractionHand.OFF_HAND))
			return;
	}
}
