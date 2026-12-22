/* (C) TAMA Studios 2025 */
package com.code.tama.tts.server.tardis.controls;

import com.code.tama.triggerapi.universal.UniversalCommon;
import com.code.tama.tts.client.TTSSounds;
import com.code.tama.tts.core.config.InteractionPreference;
import com.code.tama.tts.server.capabilities.interfaces.ITARDISLevel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

public class CoordinateLockControl extends AbstractControl {
	private ITARDISLevel lastInteracted;

	@Override
	public SoundEvent GetFailSound() {
		return SoundEvents.DISPENSER_FAIL;
	}

	@Override
	public SoundEvent GetSuccessSound() {
		return lastInteracted != null && lastInteracted.GetData().getControlData().isCoordinateLock()
				? TTSSounds.THROTTLE_ON.get()
				: TTSSounds.THROTTLE_OFF.get();
	}

	@Override
	public InteractionResult OnPrimaryInteract(ITARDISLevel itardisLevel, Entity player, int interactionPreference) {
		this.lastInteracted = itardisLevel;
		var data = itardisLevel.GetData();
		if (interactionPreference == InteractionPreference.NTM.ordinal())
			data.getControlData().setCoordinateLock(!data.getControlData().isCoordinateLock());
		else
			data.getControlData().setCoordinateLock(false);
		return InteractionResult.SUCCESS;
	}

	@Override
	public InteractionResult OnSecondaryInteract(ITARDISLevel itardisLevel, Player player, int interactionPreference) {
		this.lastInteracted = itardisLevel;
		var data = itardisLevel.GetData();
		if (interactionPreference == InteractionPreference.NTM.ordinal())
			data.getControlData().setCoordinateLock(!data.getControlData().isCoordinateLock());
		else
			data.getControlData().setCoordinateLock(true);
		return InteractionResult.SUCCESS;
	}

	@Override
	public ResourceLocation id() {
		return UniversalCommon.modRL("coordinate_lock");
	}
}
