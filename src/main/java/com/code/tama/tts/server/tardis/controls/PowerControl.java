/* (C) TAMA Studios 2025 */
package com.code.tama.tts.server.tardis.controls;

import com.code.tama.triggerapi.universal.UniversalCommon;
import com.code.tama.tts.core.config.InteractionPreference;
import com.code.tama.tts.server.capabilities.interfaces.ITARDISLevel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

public class PowerControl extends AbstractControl {
	@Override
	public SoundEvent GetFailSound() {
		return SoundEvents.NOTE_BLOCK_BIT.get();
	}

	@Override
	public SoundEvent GetSuccessSound() {
		return SoundEvents.NOTE_BLOCK_BIT.get();
	}

	@Override
	public InteractionResult OnPrimaryInteract(ITARDISLevel itardisLevel, Entity player, int interactionPreference) {
		var data = itardisLevel.GetData();
		if (interactionPreference == InteractionPreference.NTM.ordinal())
			data.SetPowered(!data.isPowered());
		else
			data.SetPowered(false);
		return InteractionResult.SUCCESS;
	}

	@Override
	public InteractionResult OnSecondaryInteract(ITARDISLevel itardisLevel, Player player, int interactionPreference) {
		var data = itardisLevel.GetData();
		if (interactionPreference == InteractionPreference.NTM.ordinal())
			data.SetPowered(!data.isPowered());
		else
			data.SetPowered(true);
		return InteractionResult.SUCCESS;
	}

	@Override
	public ResourceLocation id() {
		return UniversalCommon.modRL("power_control");
	}
}
