package com.code.tama.tts.core.items.core;

import com.code.tama.tts.core.misc.containers.SpaceCoordinate;
import com.code.tama.tts.core.tileentities.ExteriorTile;
import com.code.tama.tts.server.capabilities.caps.TARDISLevelCapability;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;

public class KeyItem extends PowerableItem implements IAttunableItem {
    public KeyItem(Properties p_41383_) {
        super(p_41383_, 0);
    }

    @Override
    public int getEnergyCapacity() {
        return 5000;
    }

    public void SummonTARDIS(ItemStack stack, BlockPos pos) {
        if (this.isAttuned(stack)) {
            TARDISLevelCapability.GetTARDISCapSupplier(this.GetAttuned(stack)).ifPresent(cap ->
            {
                long addr = cap.GetNavigationalData().getDestAddr();
                SpaceCoordinate.memSet(addr, pos);

                cap.SafeTakeoff();
            });
        }
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        BlockPos p = ctx.getClickedPos();
        if (ctx.getLevel().getBlockEntity(p) instanceof ExteriorTile t) {
            TARDISLevelCapability.GetTARDISCapSupplier(t.GetInterior()).ifPresent(tardis -> tardis.GetData().getInteriorDoorData().setLocked(!tardis.GetData().getInteriorDoorData().isLocked()));
            return InteractionResult.SUCCESS;
        }

        if (ctx.getPlayer().isCrouching()) SummonTARDIS(ctx.getItemInHand(), ctx.getClickedPos());
        return super.useOn(ctx);
    }
}
