package io.github.ike2117.wildycraft.combat;

import io.github.ike2117.wildycraft.registry.ModItems;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
//? if >=1.20.5 {
import net.minecraft.tags.EntityTypeTags;
//?} else {
/*import net.minecraft.world.entity.MobType;
*///?}

/** 1.7.10 {@code RSDropEvent}: undead mobs drop Fishing Bait one time in five. Loaders call this on mob death drops. */
public final class FishingBaitDrops {
    private FishingBaitDrops() {
    }

    /**
     * Rolls the Fishing Bait drop for {@code entity}, which died on the server.
     *
     * @return the bait to drop at the entity, not yet added to the level, or null for no drop
     */
    public static ItemEntity roll(LivingEntity entity) {
        if (entity.level().isClientSide() || !isUndead(entity) || entity.getRandom().nextInt(100) <= 79) {
            return null;
        }
        ItemEntity bait = new ItemEntity(entity.level(), entity.getX(), entity.getY(), entity.getZ(),
                new ItemStack(ModItems.FISHING_BAIT.get()));
        bait.setDefaultPickUpDelay();
        return bait;
    }

    /** Whether {@code entity} is undead, which 1.7.10 read from its creature attribute. */
    public static boolean isUndead(LivingEntity entity) {
        //? if >=1.20.5 {
        return entity.getType().builtInRegistryHolder().is(EntityTypeTags.UNDEAD);
        //?} else {
        /*return entity.getMobType() == MobType.UNDEAD;
        *///?}
    }
}
