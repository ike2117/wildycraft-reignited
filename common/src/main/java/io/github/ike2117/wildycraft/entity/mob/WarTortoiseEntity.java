package io.github.ike2117.wildycraft.entity.mob;

import io.github.ike2117.wildycraft.registry.ModEffects;
import io.github.ike2117.wildycraft.registry.ModItems;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

public final class WarTortoiseEntity extends WildyFamiliarEntity {
    public WarTortoiseEntity(EntityType<? extends WarTortoiseEntity> type, Level level) {
        super(type, level, ModItems.TESTUDO_SCROLL, 40, 18);
    }

    public static AttributeSupplier.Builder attributes() {
        return stats(1000, 12);
    }

    @Override
    protected boolean feed(ItemStack stack) {
        return stack.is(Items.COD) || stack.is(Items.SALMON) || stack.is(Items.PUFFERFISH) || stack.is(Items.TROPICAL_FISH);
    }

    @Override
    protected boolean cast(ServerLevel level, Player owner) {
        owner.addEffect(ModEffects.RESISTANCE.instance(600, 0));
        return true;
    }
}
