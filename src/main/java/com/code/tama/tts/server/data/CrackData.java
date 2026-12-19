/* (C) TAMA Studios 2026 */
package com.code.tama.tts.server.data;

import com.code.tama.triggerapi.codec.Codecs;
import com.code.tama.triggerapi.helpers.rendering.FBOHelper;
import com.code.tama.tts.server.capabilities.Capabilities;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.Setter;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.server.ServerLifecycleHooks;

import java.util.UUID;

@Getter
@Setter
@RequiredArgsConstructor
public class CrackData {
	public static Codec<CrackData> CODEC = RecordCodecBuilder.create(instance -> instance
			.group(BlockPos.CODEC.fieldOf("pos").forGetter(CrackData::getPos),
					Codecs.UUID_CODEC.fieldOf("uuid").forGetter(CrackData::getRiftUUID),
					Codec.INT.fieldOf("containedPower").forGetter(CrackData::getContainedPower))
			.apply(instance, CrackData::new));

	final BlockPos pos;
	final UUID riftUUID;
	final Level level;
	int containedPower = 0;

	@OnlyIn(Dist.CLIENT)
	public FBOHelper fboHelper;

	public void GetOuttaEre() {
		this.level.getCapability(Capabilities.LEVEL_CAPABILITY).ifPresent(cap -> cap.removeCrack(this));
	}

	public CrackData(BlockPos pos, UUID uuid, int containedPower) {
		this.pos = pos;
		this.riftUUID = uuid;
		this.containedPower = containedPower;
		if (Dist.CLIENT.isClient())
			this.level = Minecraft.getInstance().level;
		else
			this.level = ServerLifecycleHooks.getCurrentServer().overworld();
	}
}
