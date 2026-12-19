/* (C) TAMA Studios 2025 */
package com.code.tama.tts.server.tardis.controls;

import com.code.tama.triggerapi.GrammarNazi;
import com.code.tama.triggerapi.helpers.world.WorldHelper;
import com.code.tama.triggerapi.universal.UniversalCommon;
import com.code.tama.tts.core.misc.MiscUtils;
import com.code.tama.tts.core.misc.containers.SpaceTimeCoordinate;
import com.code.tama.tts.server.capabilities.interfaces.ITARDISLevel;
import com.code.tama.tts.server.data.tardis.DataUpdateValues;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

public class DimensionControl extends AbstractControl {
	@Override
	public SoundEvent GetFailSound() {
		return SoundEvents.DISPENSER_FAIL;
	}

	@Override
	public SoundEvent GetSuccessSound() {
		return SoundEvents.NOTE_BLOCK_CHIME.get();
	}

	@Override
	public InteractionResult OnPrimaryInteract(ITARDISLevel itardisLevel, Entity entity, int interactionPreference) {
		if (!itardisLevel.GetLevel().isClientSide()) {
			if (itardisLevel.GetData().getSubSystemsData().NetherReactorCoreSubsystem.isActivated())
				return InteractionResult.FAIL;

			SpaceTimeCoordinate coordinate = itardisLevel.GetNavigationalData().GetDestinationSpacetimeCoord();

			coordinate.setLevel(WorldHelper
					.getNextDimension(itardisLevel.GetNavigationalData().GetDestinationSpacetimeCoord().getLevelKey()));
			itardisLevel.GetNavigationalData().setDestination(coordinate);

			itardisLevel.UpdateClient(DataUpdateValues.NAVIGATIONAL);

			if (entity instanceof Player player)
				player.displayClientMessage(
						Component.literal("Destination Level = " + MiscUtils.getDimName(itardisLevel
								.GetNavigationalData().GetDestinationSpacetimeCoord().getLevelKey().location())),
						false);
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	public InteractionResult OnSecondaryInteract(ITARDISLevel itardisLevel, Player player, int interactionPreference) {
		if (!itardisLevel.GetLevel().isClientSide()) {
			if (itardisLevel.GetData().getSubSystemsData().NetherReactorCoreSubsystem.isActivated())
				return InteractionResult.FAIL;

			SpaceTimeCoordinate coordinate = itardisLevel.GetNavigationalData().GetDestinationSpacetimeCoord();
			coordinate.setLevel(WorldHelper
					.getNextDimension(itardisLevel.GetNavigationalData().GetDestinationSpacetimeCoord().getLevelKey()));
			itardisLevel.GetNavigationalData().setDestination(coordinate);

			itardisLevel.UpdateClient(DataUpdateValues.NAVIGATIONAL);

			player.displayClientMessage(
					Component.literal("Destination Level = " + GrammarNazi.cleanString(itardisLevel
							.GetNavigationalData().GetDestinationSpacetimeCoord().getLevelKey().location().getPath())),
					true);
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	public ResourceLocation id() {
		return UniversalCommon.modRL("dimension_control");
	}
}
