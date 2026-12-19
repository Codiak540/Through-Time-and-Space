/* (C) TAMA Studios 2025 */
package com.code.tama.tts.core.blocks.tardis;

import com.code.tama.triggerapi.boti.teleporting.SeamlessTeleport;
import com.code.tama.tts.TTSMod;
import com.code.tama.tts.client.TTSSounds;
import com.code.tama.tts.core.blocks.core.VoxelRotatedShape;
import com.code.tama.tts.core.events.TardisEvent;
import com.code.tama.tts.core.misc.containers.SpaceTimeCoordinate;
import com.code.tama.tts.core.registries.forge.TTSTileEntities;
import com.code.tama.tts.core.tileentities.DoorTile;
import com.code.tama.tts.core.tileentities.ExteriorTile;
import lombok.extern.slf4j.Slf4j;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.common.MinecraftForge;
import org.jetbrains.annotations.NotNull;

import javax.annotation.Nullable;
import java.util.function.Supplier;

import static com.code.tama.tts.server.capabilities.caps.TARDISLevelCapability.GetTARDISCapSupplier;

@Slf4j
@SuppressWarnings("deprecation")
public class DoorBlock extends Block implements EntityBlock {
	public static final VoxelRotatedShape SHAPE = new VoxelRotatedShape(CreateShape());
	public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
	private final Supplier<? extends BlockEntityType<? extends DoorTile>> doorBlock;

	public DoorBlock(Properties p_49795_) {
		super(p_49795_);
		this.doorBlock = TTSTileEntities.DOOR_TILE;
	}

	public <T extends BlockEntity> BlockEntityTicker<T> getTicker(@NotNull Level level, @NotNull BlockState state,
			@NotNull BlockEntityType<T> type) {
		return type == TTSTileEntities.DOOR_TILE.get() ? DoorTile::tick : null;
	}

	@Nullable @Override
	public BlockEntity newBlockEntity(@NotNull BlockPos pos, @NotNull BlockState state) {
		return this.doorBlock.get().create(pos, state);
	}

	@Override
	public @NotNull VoxelShape getShape(BlockState blockState, @NotNull BlockGetter blockGetter,
			@NotNull BlockPos blockPos, @NotNull CollisionContext collisionContext) {
		return SHAPE.GetShapeFromRotation(blockState.getValue(FACING));
	}

	public static VoxelShape CreateShape() {
		return Block.box(0, 0, 15, 16, 32, 16);
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.@NotNull Builder<Block, BlockState> StateDefinition) {
		super.createBlockStateDefinition(StateDefinition);
		StateDefinition.add(FACING);
	}

	@Override
	public void onPlace(@NotNull BlockState state, Level level, @NotNull BlockPos blockPos,
			@NotNull BlockState blockState, boolean p_60570_) {
		GetTARDISCapSupplier(level).ifPresent(cap -> {
			Direction direction = state.getValue(FACING);
			cap.GetData().setDoorBlock(new SpaceTimeCoordinate(blockPos), direction.getOpposite().toYRot());
		});

		super.onPlace(state, level, blockPos, blockState, p_60570_);
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		return this.defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
	}

	@Override
	public @NotNull BlockState rotate(BlockState p_54125_, Rotation p_54126_) {
		return p_54125_.setValue(FACING, p_54126_.rotate(p_54125_.getValue(FACING)));
	}

	@Override
	public @NotNull BlockState mirror(BlockState p_54122_, Mirror p_54123_) {
		return p_54122_.rotate(p_54123_.getRotation(p_54122_.getValue(FACING)));
	}

	@Override
	public void entityInside(@NotNull BlockState state, @NotNull Level level, net.minecraft.core.@NotNull BlockPos pos,
			net.minecraft.world.entity.@NotNull Entity entity) {
		if (entity.getBoundingBox().intersects(state.getShape(level, pos).bounds().move(pos)))
			GetTARDISCapSupplier(level).ifPresent(cap -> {
				if (entity.level().getBlockEntity(pos) instanceof DoorTile tile
						&& cap.GetData().getInteriorDoorData().getDoorsOpen() > 0)
					this.TeleportToExterior(entity, level);
			});
	}

	public void TeleportToExterior(Entity EntityToTeleport, Level Interior) {
		GetTARDISCapSupplier(Interior).ifPresent(cap -> {
			if (EntityToTeleport.level().isClientSide)
				return;

			TardisEvent.EntityExitTARDIS event = new TardisEvent.EntityExitTARDIS(cap, TardisEvent.State.START,
					EntityToTeleport);
			MinecraftForge.EVENT_BUS.post(event);

			if (event.isCanceled())
				return;

			try {
				BlockPos pos = cap.GetNavigationalData().GetExteriorSpaceTimeCoord().GetBlockPos()
						.relative(cap.GetNavigationalData().getFacing(), 2);
				if (Interior.getServer().getLevel(cap.GetCurrentLevel()).getBlockEntity(cap.GetNavigationalData()
						.GetExteriorSpaceTimeCoord().GetBlockPos()) instanceof ExteriorTile exteriorTile) {
					exteriorTile.SetInterior(Interior.dimension());
				}
				float yRot = -cap.GetExteriorTile().getBlockState().getValue(FACING).toYRot() + EntityToTeleport.yRotO;
				// EntityToTeleport.teleportTo(Interior.getServer().getLevel(cap.GetCurrentLevel()),
				// pos.getX(),
				// pos.getY(), pos.getZ(), Set.of(), yRot, 0);

				SeamlessTeleport.teleportTo(EntityToTeleport, Interior.getServer().getLevel(cap.GetCurrentLevel()),
						pos.getX(), pos.getY(), pos.getZ(), EntityToTeleport.getYRot() + yRot,
						EntityToTeleport.getXRot());

				((ServerPlayer) EntityToTeleport).getAbilities().flying = false;
				((ServerPlayer) EntityToTeleport).onUpdateAbilities();
				MinecraftForge.EVENT_BUS
						.post(new TardisEvent.EntityExitTARDIS(cap, TardisEvent.State.END, EntityToTeleport));
			} catch (Exception e) {
				TTSMod.LOGGER.error("EXTERIOR NOT FOUND");
			}
		});
	}

	public BlockPos GetPosForTeleport(BlockState state, BlockPos pos) {
		return pos.relative(state.getValue(FACING));
	}

	public float GetRotationForTeleport(BlockState state) {
		Direction dir = state.getValue(FACING);
		float f;
		switch (dir) {
			case NORTH -> f = 180f;
			case EAST -> f = 270f;
			case WEST -> f = 90f;
			default -> f = 0f;
		}
		return f;
	}

	@Override
	public InteractionResult use(BlockState p_60503_, Level Level, BlockPos p_60505_, Player p_60506_,
			InteractionHand hand, BlockHitResult p_60508_) {
		if (hand.equals(InteractionHand.OFF_HAND))
			return InteractionResult.PASS;
		GetTARDISCapSupplier(Level).ifPresent(cap -> {
			int oDoorsOpen = cap.GetData().getInteriorDoorData().getDoorsOpen();
			cap.GetData().getInteriorDoorData().CycleDoor();
			int doorsOpen = cap.GetData().getInteriorDoorData().getDoorsOpen();

			if (doorsOpen - oDoorsOpen == -2) {
				Level.playLocalSound(p_60505_, TTSSounds.TARDIS_DOOR_CLOSE.get(), SoundSource.BLOCKS, 0.5f, 1f, true);
			}
			if (doorsOpen - oDoorsOpen == 1) {
				Level.playLocalSound(p_60505_, TTSSounds.TARDIS_DOOR_OPEN.get(), SoundSource.BLOCKS, 0.5f, 1f, true);
			}
		});
		return super.use(p_60503_, Level, p_60505_, p_60506_, hand, p_60508_);
	}
}
