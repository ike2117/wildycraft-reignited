package io.github.ike2117.wildycraft.item;

import io.github.ike2117.wildycraft.block.RsPortalBlock;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;

public final class PortalActivatorItem extends Item {
    public PortalActivatorItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        var pos = context.getClickedPos();
        return RsPortalBlock.tryToCreatePortal(context.getLevel(), pos.above())
                || RsPortalBlock.tryToCreatePortal(context.getLevel(), pos.relative(context.getClickedFace()))
                ? InteractionResult.SUCCESS : InteractionResult.PASS;
    }
}
