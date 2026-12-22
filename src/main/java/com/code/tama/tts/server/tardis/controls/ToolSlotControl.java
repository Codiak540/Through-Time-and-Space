/* (C) TAMA Studios 2025 */
package com.code.tama.tts.server.tardis.controls;

import com.code.tama.triggerapi.universal.UniversalCommon;
import com.code.tama.tts.client.TTSSounds;
import com.code.tama.tts.server.capabilities.interfaces.ITARDISLevel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

public class ToolSlotControl extends AbstractControl {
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
		if (!itardisLevel.toolSlot().isEmpty()) {
			Vec3 pos = player.position();
			ItemEntity tool = new ItemEntity(itardisLevel.GetLevel(), pos.x, pos.y, pos.z, itardisLevel.toolSlot());
			itardisLevel.GetLevel().addFreshEntity(tool);
			itardisLevel.setToolSlot(ItemStack.EMPTY);
			return InteractionResult.SUCCESS;
		}

		return InteractionResult.FAIL;
	}

	@Override
	public InteractionResult OnSecondaryInteract(ITARDISLevel itardisLevel, Player player, int interactionPreference) {
		if (!itardisLevel.toolSlot().isEmpty())
			return InteractionResult.FAIL;

		if (player.getMainHandItem().isEmpty())
			return InteractionResult.FAIL;

		itardisLevel.setToolSlot(player.getMainHandItem().split(1));
		return InteractionResult.SUCCESS;
	}

	@Override
	public ResourceLocation id() {
		return UniversalCommon.modRL("tool_port");
	}
}
