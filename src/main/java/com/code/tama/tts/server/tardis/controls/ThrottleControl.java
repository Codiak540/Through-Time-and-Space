/* (C) TAMA Studios 2025 */
package com.code.tama.tts.server.tardis.controls;

import com.code.tama.triggerapi.universal.UniversalCommon;
import com.code.tama.tts.client.TTSSounds;
import com.code.tama.tts.core.config.InteractionPreference;
import com.code.tama.tts.server.capabilities.interfaces.ITARDISLevel;
import com.code.tama.tts.server.data.tardis.DataUpdateValues;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

public class ThrottleControl extends AbstractControl {
	ITARDISLevel itardisLevel;

	@Override
	public SoundEvent GetFailSound() {
		return SoundEvents.DISPENSER_FAIL;
	}

	@Override
	public SoundEvent GetSuccessSound() {
		return this.itardisLevel != null
				? itardisLevel.GetFlightData().isInFlight() ? TTSSounds.THROTTLE_ON.get() : TTSSounds.THROTTLE_OFF.get()
				: TTSSounds.THROTTLE_OFF.get();
	}

	@Override
	public InteractionResult OnPrimaryInteract(ITARDISLevel itardisLevel, Entity player, int interactionPreference) {
		// Only the server should trigger a stage transition
		if (itardisLevel.GetLevel().isClientSide())
			return InteractionResult.SUCCESS;

		if (interactionPreference == InteractionPreference.NTM.ordinal() && !itardisLevel.GetFlightData().isInFlight())
			return takeOff(itardisLevel);
		return land(itardisLevel);
	}

	@Override
	public InteractionResult OnSecondaryInteract(ITARDISLevel itardisLevel, Player player, int interactionPreference) {
		if (itardisLevel.GetLevel().isClientSide())
			return InteractionResult.SUCCESS;

		if (interactionPreference == InteractionPreference.NTM.ordinal() && itardisLevel.GetFlightData().isInFlight())
			return land(itardisLevel);
		return takeOff(itardisLevel);
	}

	private InteractionResult land(ITARDISLevel itardisLevel) {
		this.itardisLevel = itardisLevel;
		this.SetNeedsUpdate(true);
		this.SetAnimationState(0.0f);

		if (itardisLevel.GetFlightData().isInFlight())
			itardisLevel.Rematerialize();

		return InteractionResult.SUCCESS;
	}

	private InteractionResult takeOff(ITARDISLevel itardisLevel) {
		this.itardisLevel = itardisLevel;
		this.SetAnimationState(1.0f);

		if (itardisLevel.GetData().getControlData().isHandbrake())
			itardisLevel.setShouldRev(true);

		if (!itardisLevel.GetFlightData().IsTakingOff() && !itardisLevel.GetFlightData().isInFlight()) {
			// Dematerialize() (via PhysicalStateManager) now owns playing the
			// takeoff sound itself - don't call .Play()/.SetFinished() on it here,
			// that bypassed the sound-completion tracking PhysicalStateManager
			// relies on to know when to actually leave the Taking Off stage.
			itardisLevel.Dematerialize();
			itardisLevel.UpdateClient(DataUpdateValues.FLIGHT);
		}

		this.SetNeedsUpdate(true);
		return InteractionResult.SUCCESS;
	}

	@Override
	public ResourceLocation id() {
		return UniversalCommon.modRL("throttle");
	}
}