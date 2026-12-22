/* (C) TAMA Studios 2025 */
package com.code.tama.tts.core.networking.packets.C2S.entities;

import com.code.tama.tts.core.entities.controls.ModularControl;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.UUID;
import java.util.function.Supplier;

import static com.code.tama.tts.server.capabilities.caps.TARDISLevelCapability.GetTARDISCapSupplier;

public class ControlHitPacketC2S {

	public UUID control;
	public int interactionPreference;

	public ControlHitPacketC2S(UUID control, int interactionPreference) {
		this.control = control;
		this.interactionPreference = interactionPreference;
	}

	public static ControlHitPacketC2S decode(FriendlyByteBuf buf) {
		return new ControlHitPacketC2S(buf.readUUID(), buf.readInt());
	}

	public static void encode(ControlHitPacketC2S mes, FriendlyByteBuf buf) {
		buf.writeUUID(mes.control);
		buf.writeInt(mes.interactionPreference);
	}

	public static void handle(ControlHitPacketC2S mes, Supplier<NetworkEvent.Context> context) {
		context.get().enqueueWork(() -> {
			ModularControl control = (ModularControl) context.get().getSender().level().getServer()
					.getLevel(context.get().getSender().level().dimension()).getEntity(mes.control);
			assert control != null;
			GetTARDISCapSupplier(context.get().getSender().level()).ifPresent(
					cap -> control.OnControlDeactivate(cap, context.get().getSender(), mes.interactionPreference));
		});
		context.get().setPacketHandled(true);
	}
}
