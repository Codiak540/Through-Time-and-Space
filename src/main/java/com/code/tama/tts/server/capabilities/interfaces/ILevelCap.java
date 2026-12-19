/* (C) TAMA Studios 2025 */
package com.code.tama.tts.server.capabilities.interfaces;

import com.code.tama.tts.core.misc.containers.TIRBlockContainer;
import com.code.tama.tts.server.data.CrackData;
import com.code.tama.tts.server.data.RiftData;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.util.INBTSerializable;

import java.util.Map;
import java.util.UUID;

public interface ILevelCap extends INBTSerializable<CompoundTag> {
	Map<UUID, TIRBlockContainer> GetTIRBlocks();
	void SetTIRBlocks(Map<UUID, TIRBlockContainer> containerMap);

	void SetCrackData(Map<BlockPos, CrackData> activeCracks);

	void OnLoad(ServerPlayer player);
	void Tick();

	Map<BlockPos, RiftData> GetRiftData();
	Map<BlockPos, CrackData> GetCrackData();

	Map<AABB, RiftData> GetRiftDataAABBs();
	Map<AABB, CrackData> GetCrackDataAABBs();

	void SetRiftData(Map<BlockPos, RiftData> activeRifts);
	void addRift(BlockPos pos, RiftData data);
	void addCrack(BlockPos pos, CrackData data);
	void removeRift(RiftData rift);
	void removeCrack(CrackData rift);
}
