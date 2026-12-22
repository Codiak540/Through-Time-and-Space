/* (C) TAMA Studios 2025 */
package com.code.tama.tts.server.tardis.controls;

import com.code.tama.tts.core.config.InteractionPreference;
import com.code.tama.tts.server.capabilities.interfaces.ITARDISLevel;

import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

/**
 * A control with a value from 0 to MAX, where one step is a tenth of the range.
 */
public abstract class AbstractAnalogControl extends AbstractControl {
	protected static final int MAX = 10;

	protected abstract int getValue(ITARDISLevel itardisLevel);

	protected abstract void setValue(ITARDISLevel itardisLevel, int value);

	@Override
	public InteractionResult OnPrimaryInteract(ITARDISLevel itardisLevel, Entity entity, int interactionPreference) {
		boolean shift = entity.isCrouching();
		if (interactionPreference == InteractionPreference.NTM.ordinal())
			return change(itardisLevel, shift ? -1 : 1);
		return change(itardisLevel, shift ? -MAX : -1);
	}

	@Override
	public InteractionResult OnSecondaryInteract(ITARDISLevel itardisLevel, Player player, int interactionPreference) {
		boolean shift = player.isCrouching();
		if (interactionPreference == InteractionPreference.NTM.ordinal())
			return change(itardisLevel, shift ? -MAX : MAX);
		return change(itardisLevel, shift ? MAX : 1);
	}

	private InteractionResult change(ITARDISLevel itardisLevel, int delta) {
		setValue(itardisLevel, Math.max(0, Math.min(MAX, getValue(itardisLevel) + delta)));
		return InteractionResult.SUCCESS;
	}
}
