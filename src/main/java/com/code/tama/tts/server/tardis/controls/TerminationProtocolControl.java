/* (C) TAMA Studios 2025 */
package com.code.tama.tts.server.tardis.controls;

import com.code.tama.triggerapi.universal.UniversalCommon;
import com.code.tama.tts.client.TTSSounds;
import com.code.tama.tts.core.registries.tardis.FlightTerminationProtocolRegistry;
import com.code.tama.tts.server.capabilities.interfaces.ITARDISLevel;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

public class TerminationProtocolControl extends AbstractControl {
	@Override
	public SoundEvent GetFailSound() {
		return SoundEvents.DISPENSER_FAIL;
	}

	@Override
	public SoundEvent GetSuccessSound() {
		return TTSSounds.BUTTON_CLICK_01.get();
	}

	@Override
	public InteractionResult OnPrimaryInteract(ITARDISLevel itardisLevel, Entity player, int interactionPreference) {
		itardisLevel.GetData().getControlData().setFlightTerminationProtocol(FlightTerminationProtocolRegistry
				.CycleProt(itardisLevel.GetData().getControlData().getFlightTerminationProtocol()));
		player.sendSystemMessage(Component.translatable("tts.controls.flight_termination_protocol.use",
				itardisLevel.GetData().getControlData().getFlightTerminationProtocol().getName()));
		itardisLevel.GetLevel().playLocalSound(player.blockPosition(), this.GetSuccessSound(), SoundSource.BLOCKS, 1f,
				1f, true);
		return InteractionResult.SUCCESS;
	}

	@Override
	public InteractionResult OnSecondaryInteract(ITARDISLevel itardisLevel, Player player, int interactionPreference) {
		itardisLevel.GetData().getControlData().setFlightTerminationProtocol(FlightTerminationProtocolRegistry
				.CycleProt(itardisLevel.GetData().getControlData().getFlightTerminationProtocol()));
		player.sendSystemMessage(Component.translatable("tts.controls.flight_termination_protocol.use",
				itardisLevel.GetData().getControlData().getFlightTerminationProtocol().getName()));
		itardisLevel.GetLevel().playLocalSound(player.blockPosition(), this.GetSuccessSound(), SoundSource.BLOCKS, 1f,
				1f, true);
		return InteractionResult.SUCCESS;
	}

	@Override
	public ResourceLocation id() {
		return UniversalCommon.modRL("termination_protocol");
	}
}
