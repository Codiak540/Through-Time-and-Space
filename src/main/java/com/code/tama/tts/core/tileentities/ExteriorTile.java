/* (C) TAMA Studios 2025 */
package com.code.tama.tts.core.tileentities;

import com.code.tama.triggerapi.boti.AbstractPortalTile;
import com.code.tama.triggerapi.boti.BOTIUtils;
import com.code.tama.triggerapi.boti.teleporting.SeamlessTeleport;
import com.code.tama.triggerapi.dimensions.DimensionAPI;
import com.code.tama.triggerapi.universal.UniversalServerOnly;
import com.code.tama.tts.client.animations.consoles.ExteriorAnimationData;
import com.code.tama.tts.client.gui.ARSPos;
import com.code.tama.tts.client.gui.ARSRoomRegistry;
import com.code.tama.tts.core.achievements.TTSAchievement;
import com.code.tama.tts.core.blocks.tardis.ExteriorBlock;
import com.code.tama.tts.core.events.TardisEvent;
import com.code.tama.tts.core.misc.containers.ExteriorModelContainer;
import com.code.tama.tts.core.misc.containers.SpaceTimeCoordinate;
import com.code.tama.tts.core.networking.Networking;
import com.code.tama.tts.core.networking.packets.C2S.exterior.TriggerSyncExteriorPacketC2S;
import com.code.tama.tts.core.networking.packets.S2C.exterior.SyncTransparencyPacketS2C;
import com.code.tama.tts.core.registries.forge.TTSBlocks;
import com.code.tama.tts.core.registries.tardis.ARSRegistry;
import com.code.tama.tts.core.registries.tardis.ExteriorsRegistry;
import com.code.tama.tts.core.tileentities.multiblock.ImAMultiblock;
import com.code.tama.tts.core.worlds.TStemCreation;
import com.code.tama.tts.server.capabilities.Capabilities;
import com.code.tama.tts.server.capabilities.caps.PlayerCapability;
import com.code.tama.tts.server.capabilities.caps.TARDISLevelCapability;
import com.code.tama.tts.server.data.tardis.DataUpdateValues;
import com.code.tama.tts.server.enums.Structures;
import com.code.tama.tts.server.tardis.ExteriorState;
import com.code.tama.tts.server.threads.GetExteriorVariantThread;
import lombok.Getter;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkStatus;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.server.ServerLifecycleHooks;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.system.MemoryUtil;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

import static com.code.tama.tts.TTSMod.MODID;
import static com.code.tama.tts.server.capabilities.caps.TARDISLevelCapability.GetTARDISCapSupplier;

public class ExteriorTile extends AbstractPortalTile implements ImAMultiblock {
	public ExteriorState state = ExteriorState.LANDED;

	private ResourceKey<Level> INTERIOR_DIMENSION;

	@ApiStatus.Internal
	public long timeCreated = 0;

	@Getter
	Direction facing = Direction.NORTH;

	@Getter
	private float transparency = 1.0f; // Default fully visible
	int DoorState;
	@Getter
	public ExteriorModelContainer Model;

	public String PlacerName;
	public UUID PlacerUUID;

	@ApiStatus.Internal
	public boolean ShouldMakeDimOnNextTick = false;
	public boolean isArtificial;

	public ExteriorAnimationData exteriorAnimationData = new ExteriorAnimationData();

	public ExteriorTile(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	@Override
	protected void saveAdditional(@NotNull CompoundTag tag) {
		if (this.getBlockState().getBlock() instanceof ExteriorBlock)
			tag.putString("facing", this.getBlockState().getValue(ExteriorBlock.FACING).getName());
		else
			tag.putString("facing", this.facing.getName());
		tag.putInt("doorsOpen", this.DoorsOpen());
		if (this.PlacerUUID != null)
			tag.putUUID("placerUUID", this.PlacerUUID);
		if (this.PlacerName != null)
			tag.putString("placerName", this.PlacerName);
		tag.putInt("FlightState", this.state.ordinal());
		tag.putBoolean("artificial", this.isArtificial);

		if (this.INTERIOR_DIMENSION != null && !this.level.isClientSide) {
			assert this.level != null;
			Capabilities.getCap(Capabilities.TARDIS_LEVEL_CAPABILITY,
					this.level.getServer().getLevel(this.INTERIOR_DIMENSION)).ifPresent(cap -> {
						if (cap.GetExteriorTile() == this) {
							this.Model = cap.GetData().getExteriorModel();
							tag.put("model", ExteriorModelContainer.CODEC.encodeStart(NbtOps.INSTANCE, this.Model).get()
									.orThrow());
						}
					});
		}
		tag.putFloat("Transparency", this.transparency);
		ExteriorModelContainer.CODEC.encode(this.GetVariant(), NbtOps.INSTANCE, tag);
		assert this.level != null;
		if (!this.level.isClientSide && this.level.getServer().getLevel(this.INTERIOR_DIMENSION) != null)
			if (this.level.getServer().getLevel(this.INTERIOR_DIMENSION)
					.getCapability(Capabilities.TARDIS_LEVEL_CAPABILITY).isPresent())
				this.level.getServer().getLevel(this.INTERIOR_DIMENSION)
						.getCapability(Capabilities.TARDIS_LEVEL_CAPABILITY)
						.ifPresent(cap -> tag.putInt("doors", cap.GetData().getInteriorDoorData().getDoorsOpen()));
			else
				tag.putInt("doors", this.DoorState);
		if (this.INTERIOR_DIMENSION != null)
			tag.putString("interior", this.INTERIOR_DIMENSION.location().getPath());

		super.saveAdditional(tag);
	}

	@Override
	public BlockPos getTargetPos() {
		return super.getTargetPos();
	}

	public int CycleDoors() {
		this.SetDoorsOpen(switch (this.DoorsOpen()) {
			case 0 -> 1;
			case 1 -> 2;
			default -> 0;
		});
		return this.DoorsOpen();
	}

	public int DoorsOpen() {
		if (this.level != null && this.GetInterior() != null && !this.level.isClientSide) {
			assert this.getLevel() != null;
			return this.DoorState = this.level.getServer().getLevel(this.GetInterior())
					.getCapability(Capabilities.TARDIS_LEVEL_CAPABILITY)
					.orElse(new TARDISLevelCapability(this.getLevel().getServer().getLevel(this.INTERIOR_DIMENSION)))
					.GetData().getInteriorDoorData().getDoorsOpen();
		} else
			return this.DoorState;
	}

	@Nullable public ExteriorBlock GetBlock() {
		assert this.level != null;
		if (this.level.getServer() != null) {
			assert this.level != null;
			Block block = this.level.getServer().getLevel(this.level.dimension()).getBlockState(this.getBlockPos())
					.getBlock();
			if (block instanceof ExteriorBlock exteriorBlock)
				return exteriorBlock;
		}
		return null;
	}

	public ResourceKey<Level> GetInterior() {
		return this.INTERIOR_DIMENSION;
	}

	public ExteriorModelContainer GetVariant() {
		this.UpdateVariant();
		return this.Model == null ? ExteriorsRegistry.Get(0) : this.Model;
	}

	public void UpdateAll() {
		if (this.level == null || this.level.isClientSide
				|| this.getLevel().getServer().getLevel(this.INTERIOR_DIMENSION) == null)
			return;

		this.updateModel();
		this.updateTargetPos();
		this.setChanged();
		this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), 3);
		this.UpdateVariant();
	}

	public void PlaceInterior(Structures structure) {
		assert this.getLevel() != null;
		if (this.getLevel().isClientSide)
			return;
		ARSPos pos = new ARSPos(0, 128, 0);
		// WorldHelper.PlaceStructure(this.getLevel().getServer().getLevel(this.INTERIOR_DIMENSION),
		// pos.getOrigin(),
		// structure.GetRL());

		ServerLevel level = this.getLevel().getServer().getLevel(this.INTERIOR_DIMENSION);
		assert level != null;
		// Load the chunks the platform will be placed in
		level.getChunk(0, 0, ChunkStatus.FULL, true);
		level.getChunk(-1, 0, ChunkStatus.FULL, true);
		level.getChunk(-1, -1, ChunkStatus.FULL, true);
		level.getChunk(0, -1, ChunkStatus.FULL, true);

		BlockPos door = BlockPos.ZERO.atY(129).south();

		// Create the starting platform
		level.setBlock(BlockPos.ZERO.atY(128), Blocks.STONE.defaultBlockState(), 3);
		level.setBlock(BlockPos.ZERO.atY(128).north(), Blocks.STONE.defaultBlockState(), 3);
		level.setBlock(BlockPos.ZERO.atY(128).north().east(), Blocks.STONE.defaultBlockState(), 3);
		level.setBlock(BlockPos.ZERO.atY(128).north().west(), Blocks.STONE.defaultBlockState(), 3);
		level.setBlock(BlockPos.ZERO.atY(128).east(), Blocks.STONE.defaultBlockState(), 3);
		level.setBlock(BlockPos.ZERO.atY(128).west(), Blocks.STONE.defaultBlockState(), 3);
		level.setBlock(BlockPos.ZERO.atY(128).south(), Blocks.STONE.defaultBlockState(), 3);
		level.setBlock(BlockPos.ZERO.atY(128).south().east(), Blocks.STONE.defaultBlockState(), 3);
		level.setBlock(BlockPos.ZERO.atY(128).south().west(), Blocks.STONE.defaultBlockState(), 3);
		level.setBlock(door,
				TTSBlocks.DOOR_BLOCK.getDefaultState().setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH), 3);
		ARSRoomRegistry.placeRoom(pos, ARSRegistry.STRUCTURES_INFO.get(0));

		TARDISLevelCapability.GetTARDISCapSupplier(this.INTERIOR_DIMENSION).ifPresent(cap -> {
			cap.GetData().setDoorBlock(new SpaceTimeCoordinate(door));
			cap.GetInteriorData().setOxygenLevel(0.0f);

			this.setTargetLevel(INTERIOR_DIMENSION, cap.GetData().getInteriorDoorData().getLocation().GetBlockPos(),
					cap.GetData().getInteriorDoorData().getYRot(), true);

			((TARDISLevelCapability) cap).onCreate();
		});
	}

	public void SetDoorsOpen(int doorState) {
		if (this.level != null)
			if (!this.level.isClientSide)
				if (this.INTERIOR_DIMENSION != null)
					this.level.getServer().getLevel(this.INTERIOR_DIMENSION)
							.getCapability(Capabilities.TARDIS_LEVEL_CAPABILITY)
							.ifPresent(cap -> cap.GetData().getInteriorDoorData().setDoorsOpen(doorState));
		this.DoorState = doorState;
	}

	public void SetInterior(ResourceKey<Level> INTERIOR_DIMENSION) {
		this.INTERIOR_DIMENSION = INTERIOR_DIMENSION;
		this.UpdateAll();
	}

	public void updateTargetPos() {
		assert this.getLevel() != null;
		ServerLevel Interior = this.getLevel().getServer().getLevel(this.INTERIOR_DIMENSION);

		TARDISLevelCapability.GetTARDISCapSupplier(Interior)
				.ifPresent(cap -> this.setTargetLevel(cap.GetLevel().dimension(),
						cap.GetData().getInteriorDoorData().getLocation().GetBlockPos(), cap.GetData().getInteriorDoorData().getYRot(),
						true));
	}

	public void TeleportToInterior(Entity EntityToTeleport) {
		if (this.getLevel() == null || this.getLevel().isClientSide || this.INTERIOR_DIMENSION == null)
			return;

		if (level.getGameTime() - this.timeCreated < 1200)
			return;
		// Don't teleport if the entity in question is viewing the exterior via
		// Environment Scanner
		if (EntityToTeleport.getCapability(Capabilities.PLAYER_CAPABILITY).isPresent()
				&& !Objects.equals(EntityToTeleport.getCapability(Capabilities.PLAYER_CAPABILITY)
						.orElse(new PlayerCapability(EntityToTeleport)).GetViewingTARDIS(), ""))
			return;

		ServerLevel Interior = this.getLevel().getServer().getLevel(this.INTERIOR_DIMENSION);

		assert Interior != null;
		Interior.getCapability(Capabilities.TARDIS_LEVEL_CAPABILITY).ifPresent(cap -> {

			TardisEvent.EntityEnterTARDIS event = new TardisEvent.EntityEnterTARDIS(cap, TardisEvent.State.START,
					EntityToTeleport);
			MinecraftForge.EVENT_BUS.post(event);

			if (event.isCanceled())
				return;

			float X, Y, Z;

			BlockPos pos = cap.GetData().getInteriorDoorData().getLocation().GetBlockPos()
					.relative(Direction.fromYRot(cap.GetData().getInteriorDoorData().getYRot()).getOpposite(), 2);

			X = pos.getX() + 0.5f;
			Y = pos.getY() == 0 ? 128 : pos.getY();
			Z = pos.getZ() + 0.5f;

			float yRot = (Direction.fromYRot(cap.GetData().getInteriorDoorData().getYRot()).getOpposite().toYRot())
					+ EntityToTeleport.getYRot();
			float xRot = EntityToTeleport.getXRot();

			if (EntityToTeleport instanceof ServerPlayer player) {
				player.getAbilities().flying = false;
				player.onUpdateAbilities();
				TTSAchievement.Achievements.TARDIS_ENTRY.trigger(player);
			}
			SeamlessTeleport.teleportTo(EntityToTeleport, Interior, X, Y, Z, yRot, xRot);
			// EntityToTeleport.teleportTo(Interior, X, Y, Z, Set.of(), yRot, 0);

			MinecraftForge.EVENT_BUS
					.post(new TardisEvent.EntityEnterTARDIS(cap, TardisEvent.State.END, EntityToTeleport));
		});
	}

	public void UpdateVariant() {
		new GetExteriorVariantThread(this).start();
	}

	/**
	 * Utterly Destroys the tile entity and the linked {@link ExteriorBlock}
	 */
	public void UtterlyDestroy() {
		assert this.level != null;
		level.setBlockAndUpdate(this.getBlockPos(), Blocks.AIR.defaultBlockState());
		level.removeBlockEntity(this.getBlockPos());
		this.setRemoved();
	}

	@Override
	public void setRemoved() {
		if (this.level != null && !this.level.isClientSide
				&& !(this.level.getBlockState(this.worldPosition).getBlock() instanceof ExteriorBlock)) {
			this.removeThis(this.level, this.getBlockPos());
		}
		super.setRemoved();
	}

	@Override
	public Packet<ClientGamePacketListener> getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}

	@Override
	public @NotNull CompoundTag getUpdateTag() {
		return this.saveWithoutMetadata();
		// this.serializeNBT
	}

	@Override
	public void handleUpdateTag(CompoundTag tag) {
		this.load(tag);
		super.handleUpdateTag(tag);
	}

	@Override
	public void load(CompoundTag tag) {
		if (this.getBlockState().getBlock() instanceof ExteriorBlock) {
			this.facing = this.getBlockState().getValue(ExteriorBlock.FACING);
		} else if (tag.contains("facing")) {
			this.facing = Direction.byName(tag.getString("facing"));
		}

		if (tag.contains("model")) {
			this.Model = ExteriorModelContainer.CODEC.parse(NbtOps.INSTANCE, tag.get("model")).get().orThrow();
		}

		if (tag.hasUUID("placerUUID")) {
			this.PlacerUUID = tag.getUUID("placerUUID");
		}

		if (tag.contains("placerName", 8)) { // 8 = String type in NBT
			this.PlacerName = tag.getString("placerName");
		}

		if (tag.contains("FlightState"))
			this.state = ExteriorState.values()[tag.getInt("FlightState")];

		if (tag.contains("artificial"))
			this.isArtificial = tag.getBoolean("artificial");

		if (tag.contains("model")) {
			this.Model = ExteriorModelContainer.CODEC.parse(NbtOps.INSTANCE, tag.get("model")).get().orThrow();
		}

		if (tag.contains("interior")) {
			this.INTERIOR_DIMENSION = ResourceKey.create(Registries.DIMENSION,
					new ResourceLocation(MODID + "-tardis", tag.getString("interior")));
			this.targetLevel = this.INTERIOR_DIMENSION;
		}

		if (tag.contains("doorsOpen")) {
			this.SetDoorsOpen(tag.getInt("doorsOpen"));
		}

		super.load(tag);
	}

	@Override
	public void onChunkUnloaded() {
		assert this.level != null;
		if (!this.level.isClientSide) {
			if (this.state.equals(ExteriorState.SHOULDNTEXIST) || this.state.equals(ExteriorState.TAKINGOFF)) {
				this.UtterlyDestroy();
				return;
			}
			if (UniversalServerOnly.getServer() == null
					|| UniversalServerOnly.getServer().getLevel(this.INTERIOR_DIMENSION) == null)
				return;
			TARDISLevelCapability
					.GetTARDISCapSupplier(UniversalServerOnly.getServer().getLevel(this.INTERIOR_DIMENSION))
					.ifPresent(tardis -> {
						if (tardis.GetFlightData().IsTakingOff() || tardis.GetFlightData().isInFlight())
							this.UtterlyDestroy();
					});

			super.onChunkUnloaded();
		}
	}

	@Override
	public void onLoad() {
		super.onLoad();
		if (this.level != null) {
			if (this.level.isClientSide && false) // Shouldn't need this one either hopefully
				Networking.sendToServer(new TriggerSyncExteriorPacketC2S(this.level.dimension(),
						this.getBlockPos().getX(), this.getBlockPos().getY(), this.getBlockPos().getZ()));
			else
				this.UpdateAll();
		}
	}

	public void setClientTransparency(float alpha) {
		this.transparency = alpha;
	}

	public void setModel(int model) {
		if (model >= ExteriorsRegistry.EXTERIORS.size())
			model = 0;
		this.Model = ExteriorsRegistry.EXTERIORS.get(model);
		this.setChanged();

		if (this.level instanceof ServerLevel serverLevel) {
			ServerLevel level1 = serverLevel.getServer().getLevel(this.INTERIOR_DIMENSION);
			if (level1 != null) {
				level1.getCapability(Capabilities.TARDIS_LEVEL_CAPABILITY).ifPresent(cap -> {
					this.Model = cap.GetData().getExteriorModel();
					cap.UpdateClient(DataUpdateValues.RENDERING);
					// Networking.sendPacketToDimension(this.level.dimension(), new
					// SyncExteriorVariantPacketS2C(this.ModelIndex,
					// ExteriorVariants.GetOrdinal(this.Variant), worldPosition.getX(),
					// worldPosition.getY(), worldPosition.getZ()));
				});
			}
		}
	}

	public void updateModel() {
		// if (true)
		// return; // We shouldn't need this. Hopefully.
		if (this.level instanceof ServerLevel serverLevel) {
			ServerLevel level1 = serverLevel.getServer().getLevel(this.INTERIOR_DIMENSION);
			if (level1 != null) {
				level1.getCapability(Capabilities.TARDIS_LEVEL_CAPABILITY).ifPresent(cap -> {
					this.Model = cap.GetData().getExteriorModel();
					// cap.UpdateClient(DataUpdateValues.RENDERING);
					// Networking.sendPacketToDimension(this.level.dimension(),
					// new SyncExteriorPacketS2C(state, DoorsOpen(),
					// ExteriorsRegistry.GetOrdinal(cap.GetData().getExteriorModel()), targetLevel,
					// targetY, targetPos, this.getBlockPos().getX(), this.getBlockPos().getY(),
					// this.getBlockPos().getZ()));
					this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(),
							Block.UPDATE_CLIENTS);
					this.setChanged();
				});
			}
		}
	}

	public void setTransparency(float alpha) {
		this.transparency = alpha;
		setChanged();

		if (level instanceof ServerLevel serverLevel) {
			// Notify clients of the update using a block update
			serverLevel.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);

			// Send the custom packet to all nearby players (example: radius of 64 blocks)
			for (ServerPlayer player : serverLevel.getServer().getPlayerList().getPlayers()) {
				if (player.blockPosition().closerThan(worldPosition, 64)) {
					Networking.sendToPlayer(player, new SyncTransparencyPacketS2C(transparency, worldPosition.getX(),
							worldPosition.getY(), worldPosition.getZ()));
				}
			}
		}
	}

	@Override
	public void tick() {
		if (this.state.equals(ExteriorState.SHOULDNTEXIST))
			this.UtterlyDestroy();

		if (this.ShouldMakeDimOnNextTick) {
			this.timeCreated = this.level.getGameTime();
			makeInterior(this.isArtificial);
		}

		if (this.GetInterior() == null)
			return;

		if (level != null) {
			level.getServer().getLevel(this.GetInterior()).getCapability(Capabilities.TARDIS_LEVEL_CAPABILITY)
					.ifPresent(cap -> {
						if (((!this.getBlockPos()
								.equals(cap.GetNavigationalData().GetExteriorSpaceTimeCoord().GetBlockPos())))
								|| cap.GetFlightData().isInFlight()) {
							if (level.getBlockState(cap.GetNavigationalData().GetExteriorSpaceTimeCoord().GetBlockPos())
									.equals(TTSBlocks.EXTERIOR_BLOCK.getDefaultState()))
								this.UtterlyDestroy();
							else
								cap.GetNavigationalData()
										.SetExteriorLocation(new SpaceTimeCoordinate(this.getBlockPos()));
						}

						if (this.targetLevel == null) {
							this.setTargetLevel(cap.GetLevel().dimension(),
									cap.GetData().getInteriorDoorData().getLocation().GetBlockPos(),
									cap.GetData().getInteriorDoorData().getYRot(), true);
							BOTIUtils.updateChunkModel(this);
						}
					});
		}
	}

	private void makeInterior(boolean isArtificial) {
		assert this.level != null;
		if (this.level.getPlayerByUUID(this.PlacerUUID) != null)
			TTSAchievement.Achievements.CREATED_TARDIS
					.trigger((ServerPlayer) this.level.getPlayerByUUID(this.PlacerUUID));

		if (level.isClientSide || level.getServer() == null)
			return;
		level.getServer().execute(() -> {
			UUID tardisUUID = UUID.randomUUID();
			long ownedTARDISes = MemoryUtil.nmemAlloc(Integer.BYTES);
			if (this.PlacerUUID != null) {
				Player p = ServerLifecycleHooks.getCurrentServer().getPlayerList().getPlayer(this.PlacerUUID);
				p.getCapability(Capabilities.PLAYER_CAPABILITY).ifPresent((cap) -> {
					System.out.println("Hey!");
					cap.AddOwnedTARDIS(String.valueOf(tardisUUID));
					MemoryUtil.memPutInt(ownedTARDISes, cap.GetOwnedTARDISes());
				});
			}

			ResourceKey<Level> resourceKey = ResourceKey.create(Registries.DIMENSION,
					new ResourceLocation(MODID + "-tardis", "owner-" + this.PlacerName.toLowerCase() + "-count-"
							+ MemoryUtil.memGetInt(ownedTARDISes) + "-uuid-" + tardisUUID));

			ServerLevel tardisLevel;

			if (isArtificial)
				tardisLevel = DimensionAPI.get().getOrCreateLevel(level.getServer(), resourceKey,
						() -> TStemCreation.createArtificialTARDISLevelStem(level.getServer()));
			else
				tardisLevel = DimensionAPI.get().getOrCreateLevel(level.getServer(), resourceKey,
						() -> TStemCreation.createNaturalTARDISLevelStem(level.getServer()));

			GetTARDISCapSupplier(tardisLevel).ifPresent((cap) -> {
				cap.SetExteriorTile(this);
				assert this.getLevel() != null;
				cap.GetNavigationalData().setLocDimensionKey(this.getLevel().dimension());
				cap.GetNavigationalData().SetExteriorLocation(new SpaceTimeCoordinate(this.getBlockPos()));
				BlockPos loc = cap.GetNavigationalData().GetExteriorSpaceTimeCoord().GetBlockPos();
				cap.GetNavigationalData().setDestination(new SpaceTimeCoordinate(
						level.getBlockRandomPos(loc.getX(), loc.getY(), loc.getZ(), 500000).atY(64)));
				cap.GetNavigationalData().SetCurrentLevel(this.level.dimension());
				cap.GetData().setOwnerUUID(this.PlacerUUID);
			});

			this.INTERIOR_DIMENSION = tardisLevel.dimension();
			this.PlaceInterior(Structures.CleanInterior);

			ServerPlayer player = ServerLifecycleHooks.getCurrentServer().getPlayerList().getPlayer(this.PlacerUUID);

			if (player != null) {
				player.getCapability(Capabilities.PLAYER_CAPABILITY)
						.ifPresent(cap -> cap.AddOwnedTARDIS(this.INTERIOR_DIMENSION.location().getPath()));
			}
		});
		this.ShouldMakeDimOnNextTick = false;
	}

	@Override
	public void onSlaveRemoved() {
		if (this.level != null && !this.level.isClientSide)
			this.level.removeBlock(this.getBlockPos(), false); // don't just removeBlockEntity
	}

	@Override
	public List<BlockPos> getPositions() {
		return List.of(BlockPos.ZERO.above());
	}
}