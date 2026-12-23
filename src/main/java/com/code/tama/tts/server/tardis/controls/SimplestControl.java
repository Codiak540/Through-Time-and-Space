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
import net.minecraft.world.entity.player.Player;

import java.util.function.BiConsumer;

public class SimplestControl extends AbstractControl {
	private final BiConsumer<ITARDISLevel, Integer> onInteract;
	private final BiConsumer<ITARDISLevel, Integer> onInteractLeft;
	private final String name;

	public SimplestControl(String name, BiConsumer<ITARDISLevel, Integer> onInteract) {
		this.name = name;
		this.onInteract = onInteract;
		this.onInteractLeft = onInteract;
	}

	public SimplestControl(String name, BiConsumer<ITARDISLevel, Integer> onInteract, BiConsumer<ITARDISLevel, Integer> onInteractLeft) {
		this.name = name;
		this.onInteract = onInteract;
		this.onInteractLeft = onInteractLeft;
	}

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
		this.onInteractLeft.accept(itardisLevel, interactionPreference);
		return InteractionResult.SUCCESS;
	}

	@Override
	public InteractionResult OnSecondaryInteract(ITARDISLevel itardisLevel, Player player, int interactionPreference) {
		this.onInteract.accept(itardisLevel, interactionPreference);

		return InteractionResult.SUCCESS;
	}

	@Override
	public ResourceLocation id() {
		return UniversalCommon.modRL(this.name);
	}
}
