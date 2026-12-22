/* (C) TAMA Studios 2025 */
package com.code.tama.tts.core.items.gadgets;

import com.code.tama.triggerapi.GrammarNazi;
import com.code.tama.triggerapi.helpers.ThreadUtils;
import com.code.tama.tts.client.manual.ManualScreen;
import com.code.tama.tts.core.items.core.IAttunableItem;
import com.code.tama.tts.core.items.core.PowerableItem;
import com.code.tama.tts.core.registries.misc.SonicModeRegistry;
import com.code.tama.tts.server.capabilities.Capabilities;
import com.code.tama.tts.server.sonic.*;
import lombok.Getter;
import lombok.Setter;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BrushableBlock;
import net.minecraft.world.level.block.entity.BrushableBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.registries.RegistryObject;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

public class SonicItem extends PowerableItem implements IAttunableItem {
	private final int Variants;
	AtomicInteger howClose = new AtomicInteger(0);

	@Getter
	@Setter
	public @NotNull SonicMode InteractionType = new SonicBlockMode();

	@Override
	public int getEnergyCapacity() {
		return 1000;
	}

	public SonicItem(Item.Properties properties, int variants) {
		super(properties.setNoRepair(), 0);
		this.Variants = variants;
	}

	@Override
	public @NotNull ItemStack getDefaultInstance() {
		ItemStack stack = super.getDefaultInstance();
		stack.getOrCreateTag().putInt("chapter", 9);
		return stack;
	}

	@SuppressWarnings("deprecation")
	private @NotNull HitResult calculateHitResult(LivingEntity livingEntity) {
		final double MAX_BRUSH_DISTANCE = Math.sqrt(ServerGamePacketListenerImpl.MAX_INTERACTION_DISTANCE) - 1.0;
		return ProjectileUtil.getHitResultOnViewVector(livingEntity,
				entity -> !entity.isSpectator() && entity.isPickable(), MAX_BRUSH_DISTANCE);
	}

	public void CycleVariant(ItemStack stack) {
		CompoundTag tag = stack.getOrCreateTag();
		int Variant = GetVariant(stack);
		if (Variant < this.Variants)
			Variant++;
		else
			Variant = 1;
		tag.putInt("CustomModelData", Variant);
		stack.setTag(tag);
	}

	public int GetVariant(ItemStack stack) {
		if (stack.getOrCreateTag().contains("CustomModelData"))
			return IsExtended(stack)
					? stack.getOrCreateTag().getInt("CustomModelData") / 100
					: stack.getOrCreateTag().getInt("CustomModelData");
		return 1;
	}

	public boolean IsExtended(ItemStack stack) {
		if (stack.getOrCreateTag().contains("CustomModelData"))
			return stack.getOrCreateTag().getInt("CustomModelData") >= 100;
		return false;
	}

	public void SetVariant(ItemStack stack, int Variant) {
		Variant = Math.max(Math.min(Variant, this.Variants), 1);
		CompoundTag tag = stack.getOrCreateTag();
		if (IsExtended(stack))
			Variant *= 100;
		tag.putInt("CustomModelData", Variant);
		stack.setTag(tag);
	}

	public void ToggleExtend(ItemStack stack) {
		CompoundTag tag = stack.getOrCreateTag();
		// Invert CustomModelData sign
		int Variant = 100;
		if (tag.contains("CustomModelData")) {
			Variant = tag.getInt("CustomModelData");
			if (Variant >= 100)
				Variant /= 100;
			else
				Variant *= 100;
		}
		tag.putInt("CustomModelData", Variant);
		stack.setTag(tag);
	}

	@Override
	public void appendHoverText(@NotNull ItemStack stack, @Nullable Level worldIn, List<Component> tooltip,
			@NotNull TooltipFlag flagIn) {
		tooltip.add(Component.literal("Sonic Screwdriver! Doesn't work on wood and allat"));
		tooltip.add(Component.literal("Power - " + GetPower(stack)));
		tooltip.add(Component.translatable("tooltip.tts.ctrl"));
		if (Screen.hasControlDown()) {
			Minecraft.getInstance().setScreen(new ManualScreen(stack));
		}
		super.appendHoverText(stack, worldIn, tooltip, flagIn);
	}

	public boolean canAttackBlock(@NotNull BlockState state, @NotNull Level level, @NotNull BlockPos pos,
			@NotNull Player p_41444_) {
		if (this.InteractionType instanceof SonicBuilderMode sonicBuilderMode) {
			sonicBuilderMode.handleInteraction(p_41444_, state, level, pos, false,
					p_41444_.getItemInHand(InteractionHand.MAIN_HAND), this.getDescriptionId());
			return false;
		}

		return false;
	}

	@Override
	public void onUseTick(@NotNull Level level, @NotNull LivingEntity livingEntity, @NotNull ItemStack itemStack,
			int i) {
		// if (this.InteractionType != SonicInteractionType.SCANNER) return;
		// if Item durability (powah) is 0, stop using
		super.onUseTick(level, livingEntity, itemStack, i);

		if (i >= 0 && livingEntity instanceof Player player) {
			HitResult hitResult = this.calculateHitResult(livingEntity);
			if (hitResult instanceof BlockHitResult blockHitResult && hitResult.getType() == HitResult.Type.BLOCK) {
				int j = this.getUseDuration(itemStack) - i + 1;
				boolean bl = j % 10 == 5;
				if (bl) {
					BlockPos blockPos = blockHitResult.getBlockPos();
					BlockState blockState = level.getBlockState(blockPos);
					SoundEvent soundEvent;
					if (blockState.getBlock() instanceof BrushableBlock brushableBlock) {
						soundEvent = brushableBlock.getBrushSound();
					} else {
						soundEvent = SoundEvents.BRUSH_GENERIC;
					}

					level.playSound(player, blockPos, soundEvent, SoundSource.BLOCKS);
					if (!level.isClientSide()
							&& level.getBlockEntity(blockPos) instanceof BrushableBlockEntity brushableBlockEntity) {
						boolean bl2 = brushableBlockEntity.brush(level.getGameTime(), player,
								blockHitResult.getDirection());
						if (bl2) {
							EquipmentSlot equipmentSlot = itemStack.equals(player.getItemBySlot(EquipmentSlot.OFFHAND))
									? EquipmentSlot.OFFHAND
									: EquipmentSlot.MAINHAND;
							itemStack.hurtAndBreak(1, livingEntity,
									livingEntityx -> livingEntityx.broadcastBreakEvent(equipmentSlot));
						}
					}
				}

				return;
			}

			livingEntity.releaseUsingItem();
		} else {
			livingEntity.releaseUsingItem();
		}
	}

	@Override
	public @NotNull InteractionResultHolder<ItemStack> use(@NotNull Level level, @NotNull Player player,
			@NotNull InteractionHand interactionHand) {
		if (interactionHand == InteractionHand.OFF_HAND) {
			if (player.isCrouching())
				CycleVariant(player.getOffhandItem());
			else
				ToggleExtend(player.getOffhandItem());
			return InteractionResultHolder.success(player.getOffhandItem());
		}
		if (player.isCrouching()) {
			RegistryObject<SonicMode> nextMode = SonicModeRegistry
					.getFromOrdinal((SonicModeRegistry.ordinal(this.InteractionType) + 1));
			if (!player.level().isClientSide) {
				this.InteractionType = nextMode.get();
				player.sendSystemMessage(Component.literal(GrammarNazi.cleanString(nextMode.get().getName())));
			}

		} else {
			if (super.use(level, player, interactionHand).getResult().equals(InteractionResult.FAIL))
				return InteractionResultHolder.fail(player.getItemInHand(interactionHand));

			this.useOn(new UseOnContext(player, interactionHand,
					new BlockHitResult(player.getEyePosition(), player.getDirection(),
							BlockPos.containing(player.getEyePosition().add(player.getViewVector(1.0F).scale(5.0D))),
							false)));
		}
		return super.use(level, player, interactionHand);
	}

	@Override
	public @NotNull InteractionResult useOn(@NotNull UseOnContext useOnContext) {
		if (useOnContext.getHand() == InteractionHand.OFF_HAND) {
			assert useOnContext.getPlayer() != null;
			if (useOnContext.getPlayer().isCrouching())
				CycleVariant(useOnContext.getItemInHand());
			else
				ToggleExtend(useOnContext.getItemInHand());
			return InteractionResultHolder.success(useOnContext.getPlayer().getOffhandItem()).getResult();
		}

		assert useOnContext.getPlayer() != null;
		useOnContext.getItemInHand().setDamageValue(useOnContext.getItemInHand().getDamageValue() + 10);
		// useOnContext.getItemInHand().hurtAndBreak(
		// 1, useOnContext.getPlayer(), livingEntityx ->
		// livingEntityx.broadcastBreakEvent(InteractionHand.MAIN_HAND));
		// useOnContext.getPlayer().getCooldowns().addCooldown(this, 20);

		this.InteractionType.onUse(useOnContext);
		return InteractionResult.SUCCESS;
	}

	@Override
	public void inventoryTick(ItemStack p_41404_, Level p_41405_, Entity entity, int p_41407_, boolean p_41408_) {
		super.inventoryTick(p_41404_, p_41405_, entity, p_41407_, p_41408_);
		if (this.InteractionType instanceof SonicRiftMode) {
			// 7 16 31 63
			// if(p_41405_.getGameTime() & 31)

			if (this.howClose.get() == 0)
				ThreadUtils.RunThread(() -> {
					p_41405_.getCapability(Capabilities.LEVEL_CAPABILITY).ifPresent((cap) -> {
						cap.GetRiftData().forEach((b, r) -> {
							if (b.closerToCenterThan(entity.position(), 50)) {
								this.howClose.set(1);
								return;
							}
							if (b.closerToCenterThan(entity.position(), 100)) {
								this.howClose.set(2);
								return;
							}
							if (b.closerToCenterThan(entity.position(), 500)) {
								this.howClose.set(3);
								return;
							}
							if (b.closerToCenterThan(entity.position(), 1000)) {
								this.howClose.set(4);
								return;
							}
						});
					});
				}, "RiftDetection");

			if (this.howClose.get() != 0) {
				switch (howClose.get()) {
					case 1 :
						if ((p_41405_.getGameTime() & 7) == 0) {
							p_41405_.playSound(entity, entity.blockPosition(), SoundEvents.NOTE_BLOCK_BIT.value(),
									SoundSource.BLOCKS, 1f, 1f);
							howClose.set(0);
						}
						break;
					case 2 :
						if ((p_41405_.getGameTime() & 15) == 0) {
							p_41405_.playSound(entity, entity.blockPosition(), SoundEvents.NOTE_BLOCK_BIT.value(),
									SoundSource.BLOCKS, 1f, 0.7f);
							howClose.set(0);
						}
						break;
					case 3 :
						if ((p_41405_.getGameTime() & 31) == 0) {
							p_41405_.playSound(entity, entity.blockPosition(), SoundEvents.NOTE_BLOCK_BIT.value(),
									SoundSource.BLOCKS, 1f, 0.4f);
							howClose.set(0);
						}
						break;
					case 4 :
						if ((p_41405_.getGameTime() & 63) == 0) {
							p_41405_.playSound(entity, entity.blockPosition(), SoundEvents.NOTE_BLOCK_BIT.value(),
									SoundSource.BLOCKS, 1f, 0.1f);
							howClose.set(0);
						}
						break;
				}
			}
		}

		if (this.InteractionType instanceof SonicCrackMode) {
			// 7 16 31 63
			// if(p_41405_.getGameTime() & 31)

			if (this.howClose.get() == 0)
				ThreadUtils.RunThread(() -> {
					p_41405_.getCapability(Capabilities.LEVEL_CAPABILITY).ifPresent((cap) -> {
						cap.GetCrackData().forEach((b, r) -> {
							if (b.closerToCenterThan(entity.position(), 50)) {
								this.howClose.set(1);
								return;
							}
							if (b.closerToCenterThan(entity.position(), 100)) {
								this.howClose.set(2);
								return;
							}
							if (b.closerToCenterThan(entity.position(), 500)) {
								this.howClose.set(3);
								return;
							}
							if (b.closerToCenterThan(entity.position(), 1000)) {
								this.howClose.set(4);
								return;
							}
						});
					});
				}, "CrackDetection");

			if (this.howClose.get() != 0) {
				switch (howClose.get()) {
					case 1 :
						if ((p_41405_.getGameTime() & 7) == 0) {
							p_41405_.playSound(entity, entity.blockPosition(), SoundEvents.NOTE_BLOCK_BIT.value(),
									SoundSource.BLOCKS, 1f, 1f);
							howClose.set(0);
						}
						break;
					case 2 :
						if ((p_41405_.getGameTime() & 15) == 0) {
							p_41405_.playSound(entity, entity.blockPosition(), SoundEvents.NOTE_BLOCK_BIT.value(),
									SoundSource.BLOCKS, 1f, 0.7f);
							howClose.set(0);
						}
						break;
					case 3 :
						if ((p_41405_.getGameTime() & 31) == 0) {
							p_41405_.playSound(entity, entity.blockPosition(), SoundEvents.NOTE_BLOCK_BIT.value(),
									SoundSource.BLOCKS, 1f, 0.4f);
							howClose.set(0);
						}
						break;
					case 4 :
						if ((p_41405_.getGameTime() & 63) == 0) {
							p_41405_.playSound(entity, entity.blockPosition(), SoundEvents.NOTE_BLOCK_BIT.value(),
									SoundSource.BLOCKS, 1f, 0.1f);
							howClose.set(0);
						}
						break;
				}
			}
		}
	}
}
