/* (C) TAMA Studios 2025 */
package com.code.tama.tts.server.tardis.controls;

import com.code.tama.triggerapi.universal.UniversalCommon;
import com.code.tama.tts.client.TTSSounds;
import com.code.tama.tts.server.capabilities.interfaces.ITARDISLevel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;

public class ArtronPacketOutput extends AbstractAnalogControl {
	@Override
	public SoundEvent GetFailSound() {
		return SoundEvents.DISPENSER_FAIL;
	}

	@Override
	public SoundEvent GetSuccessSound() {
		return TTSSounds.BUTTON_CLICK_01.get();
	}

	@Override
	protected int getValue(ITARDISLevel itardisLevel) {
		return itardisLevel.GetData().getControlData().ArtronPacketOutput;
	}

	@Override
	protected void setValue(ITARDISLevel itardisLevel, int value) {
		itardisLevel.GetData().getControlData().setArtronPacketOutput(value);
	}

	@Override
	public ResourceLocation id() {
		return UniversalCommon.modRL("artron_packet_output");
	}
}
