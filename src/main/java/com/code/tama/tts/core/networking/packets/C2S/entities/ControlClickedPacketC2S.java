/* (C) TAMA Studios 2025 */
package com.code.tama.tts.core.networking.packets.C2S.entities;

import com.code.tama.triggerapi.universal.UniversalServerOnly;
import com.code.tama.tts.core.entities.controls.ModularControl;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.UUID;
import java.util.function.Supplier;

import static com.code.tama.tts.server.capabilities.caps.TARDISLevelCapability.GetTARDISCap;

public class ControlClickedPacketC2S {

	public UUID control;
	public int preference;

	public ControlClickedPacketC2S(UUID control, int preference) {
		this.control = control;
	}

	public static ControlClickedPacketC2S decode(FriendlyByteBuf buf) {
		return new ControlClickedPacketC2S(buf.readUUID(), buf.readInt());
	}

	public static void encode(ControlClickedPacketC2S mes, FriendlyByteBuf buf) {
		buf.writeUUID(mes.control);
		buf.writeInt(mes.preference);
	}

	public static void handle(ControlClickedPacketC2S mes, Supplier<NetworkEvent.Context> context) {
		context.get().enqueueWork(() -> {
			ModularControl control = (ModularControl) UniversalServerOnly.getServer()
					.getLevel(context.get().getSender().level().dimension()).getEntity(mes.control);
			assert control != null;
			control.OnControlActivate(GetTARDISCap(context.get().getSender().level()), context.get().getSender(),
					mes.preference);
		});
		context.get().setPacketHandled(true);
	}
}
