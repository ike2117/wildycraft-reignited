package io.github.ike2117.wildycraft.fabric;

import com.mojang.datafixers.util.Pair;
import io.github.ike2117.wildycraft.WildycraftMod;
import io.github.ike2117.wildycraft.block.GielinorFarmlandBlock;
import io.github.ike2117.wildycraft.fabric.mixin.HoeItemAccessor;
import io.github.ike2117.wildycraft.fabric.mixin.SpawnPlacementsAccessor;
import io.github.ike2117.wildycraft.platform.MobRegistrations;
import net.minecraft.world.entity.Mob;
import io.github.ike2117.wildycraft.registry.ModBlocks;
import io.github.ike2117.wildycraft.registry.ModDispenseBehaviors;
import java.util.function.Consumer;
import net.fabricmc.api.ModInitializer;
import net.minecraft.world.item.HoeItem;
import net.minecraft.world.item.context.UseOnContext;

public final class WildycraftFabric implements ModInitializer {
    @Override
    public void onInitialize() {
        WildycraftMod.init();
        ModDispenseBehaviors.register();
        MobRegistrations.spawnPlacements().forEach(WildycraftFabric::registerSpawnPlacement);
        // A hoe tills Gielinor Soil into Gielinor Farmland when the block above is air, like vanilla dirt (MagicEvent).
        // HoeItem runs the action on the server only, after the air check, and then wears the hoe itself, so the extra
        // point here makes the two points 1.7.10 charged.
        Consumer<UseOnContext> till = HoeItem.changeIntoState(ModBlocks.GIELINOR_FARMLAND.get().defaultBlockState());
        HoeItemAccessor.wildycraft$tillables().put(ModBlocks.GIELINOR_SOIL.get(), Pair.of(HoeItem::onlyIfAirAbove, context -> {
            till.accept(context);
            GielinorFarmlandBlock.damageHoe(context);
        }));
    }

    private static <T extends Mob> void registerSpawnPlacement(MobRegistrations.SpawnPlacementEntry<T> entry) {
        SpawnPlacementsAccessor.wildycraft$register(entry.type().get(), entry.kind().vanilla(), entry.heightmap(),
                entry.predicate());
    }
}
