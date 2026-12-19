package io.github.ike2117.wildycraft.item;

import io.github.ike2117.wildycraft.entity.mob.WildyFamiliarEntity;
import java.util.function.Supplier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;

public final class SummoningPouchItem extends Item {
    private final Supplier<? extends EntityType<? extends WildyFamiliarEntity>> type;

    public SummoningPouchItem(Properties properties, Supplier<? extends EntityType<? extends WildyFamiliarEntity>> type) {
        super(properties);
        this.type = type;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        var player = context.getPlayer();
        var pos = context.getClickedPos().relative(context.getClickedFace());
        if (player == null || !context.getLevel().isEmptyBlock(pos)
                || !player.mayUseItemAt(pos, context.getClickedFace(), context.getItemInHand())) return InteractionResult.FAIL;
        if (context.getLevel() instanceof ServerLevel level) {
            //? if >=1.21.2 {
            var familiar = type.get().create(level, net.minecraft.world.entity.EntitySpawnReason.SPAWN_ITEM_USE);
            //?} else {
            /*var familiar = type.get().create(level);
            *///?}
            if (familiar == null) return InteractionResult.FAIL;
            familiar.setPos(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
            familiar.tame(player);
            if (!level.addFreshEntity(familiar)) return InteractionResult.FAIL;
            if (!player.getAbilities().instabuild) context.getItemInHand().shrink(1);
        }
        return InteractionResult.SUCCESS;
    }
}
