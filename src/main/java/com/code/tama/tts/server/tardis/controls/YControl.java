/* (C) TAMA Studios 2025 */
package com.code.tama.tts.server.tardis.controls;

import com.code.tama.triggerapi.universal.UniversalCommon;
import com.code.tama.tts.client.TTSSounds;
import com.code.tama.tts.core.config.InteractionPreference;
import com.code.tama.tts.server.capabilities.interfaces.ITARDISLevel;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

public class YControl extends AbstractControl {
	@Override
	public SoundEvent GetFailSound() {
		return SoundEvents.DISPENSER_FAIL;
	}

	@Override
	public SoundEvent GetSuccessSound() {
		return TTSSounds.BUTTON_CLICK_01.get();
	}

	@Override
	public InteractionResult OnPrimaryInteract(ITARDISLevel itardisLevel, Entity entity, int interactionPreference) {
		// NTM: click adds, shift subtracts. Otherwise: click subtracts, shift adds.
		boolean add = (interactionPreference == InteractionPreference.NTM.ordinal()) != entity.isCrouching();
		itardisLevel.GetNavigationalData()
				.setDestination(itardisLevel.GetNavigationalData().GetDestinationSpacetimeCoord()
						.AddY(add
								? itardisLevel.GetNavigationalData().getIncrement()
								: -itardisLevel.GetNavigationalData().getIncrement()));
		if (entity instanceof Player player)
			player.displayClientMessage(
					Component.literal("Current Destination = "
							+ itardisLevel.GetNavigationalData().GetDestinationSpacetimeCoord().ReadableString()),
					true);
		return InteractionResult.SUCCESS;
	}

	@Override
	public InteractionResult OnSecondaryInteract(ITARDISLevel itardisLevel, Player player, int interactionPreference) {
		itardisLevel.GetNavigationalData()
				.setDestination(itardisLevel.GetNavigationalData().GetDestinationSpacetimeCoord()
						.AddY(player.isCrouching()
								? -itardisLevel.GetNavigationalData().getIncrement()
								: itardisLevel.GetNavigationalData().getIncrement()));
		player.displayClientMessage(Component.literal("Current Destination = "
				+ itardisLevel.GetNavigationalData().GetDestinationSpacetimeCoord().ReadableString()), true);
		return InteractionResult.SUCCESS;
	}

	@Override
	public ResourceLocation id() {
		return UniversalCommon.modRL("y_control");
	}
}
