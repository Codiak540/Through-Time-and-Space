/* (C) TAMA Studios 2025 */
package com.code.tama.tts.server.tardis.controls;

import com.code.tama.triggerapi.universal.UniversalCommon;
import com.code.tama.tts.server.capabilities.interfaces.ITARDISLevel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;

public class HelmicRegulatorControl extends AbstractAnalogControl {
	@Override
	public SoundEvent GetFailSound() {
		return SoundEvents.DISPENSER_FAIL;
	}

	@Override
	public SoundEvent GetSuccessSound() {
		return SoundEvents.CROSSBOW_SHOOT;
	}

	@Override
	protected int getValue(ITARDISLevel itardisLevel) {
		return itardisLevel.GetData().getControlData().getHelmicRegulator();
	}

	@Override
	protected void setValue(ITARDISLevel itardisLevel, int value) {
		itardisLevel.GetData().getControlData().setHelmicRegulator(value);
	}

	@Override
	public ResourceLocation id() {
		return UniversalCommon.modRL("helmic_regulator");
	}
}
