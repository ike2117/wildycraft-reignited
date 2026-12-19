package io.github.ike2117.wildycraft.fabric.mixin;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.level.levelgen.Heightmap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;
//? if >=1.20.5 {
import net.minecraft.world.entity.SpawnPlacementType;
//?}

/** Exposes {@code SpawnPlacements.register} so Fabric needs no Fabric API biome or entity module. */
@Mixin(SpawnPlacements.class)
public interface SpawnPlacementsAccessor {
    @Invoker("register")
    //? if >=1.20.5 {
    static <T extends Mob> void wildycraft$register(EntityType<T> type, SpawnPlacementType placement,
                                                    Heightmap.Types heightmap, SpawnPlacements.SpawnPredicate<T> predicate) {
    //?} else {
    /*static <T extends Mob> void wildycraft$register(EntityType<T> type, SpawnPlacements.Type placement,
                                                    Heightmap.Types heightmap, SpawnPlacements.SpawnPredicate<T> predicate) {
    *///?}
        throw new AssertionError();
    }
}
