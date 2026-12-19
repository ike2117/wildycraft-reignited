package wildycraft.qa;

import io.github.ike2117.wildycraft.registry.ModBlocks;
import io.github.ike2117.wildycraft.registry.ModDamageTypes;
import io.github.ike2117.wildycraft.registry.ModItems;
import io.github.ike2117.wildycraft.world.ModDimensions;
import java.util.List;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.item.Items;

final class TravelTerrainChecks {
    static void run(Checks checks, HolderLookup.Provider lookup) {
        var key = Reloaded.id("wildycraft:gielinor");
        checks.check("terrain codecs", BuiltInRegistries.BIOME_SOURCE.containsKey(key)
                && BuiltInRegistries.CHUNK_GENERATOR.containsKey(key), key);
        checks.check("Gielinor height", lookup.lookupOrThrow(Registries.DIMENSION_TYPE)
                .getOrThrow(ModDimensions.GIELINOR_TYPE).value().height() == 256, key);
        for (var biome : List.of(ModDimensions.COMMON_FOREST, ModDimensions.COMMON_DESERT, ModDimensions.WILDERNESS,
                ModDimensions.FREMENNIK_ICELANDS, ModDimensions.MORYTANIA, ModDimensions.VOLCANIC_LANDS)) {
            checks.check("registered " + biome, lookup.lookupOrThrow(Registries.BIOME).get(biome).isPresent(), biome);
        }
        var taint = lookup.lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(ModDamageTypes.TAINT);
        checks.check("taint tags", taint.is(DamageTypeTags.BYPASSES_ARMOR) && taint.is(DamageTypeTags.WITCH_RESISTANT_TO), taint);
        checks.check("portal has no item", ModBlocks.RS_PORTAL.get().asItem() == Items.AIR, key);
        var activator = ModItems.PORTAL_ACTIVATOR.get().getDefaultInstance();
        checks.check("reusable activator", activator.getMaxStackSize() == 1 && !activator.isDamageableItem(), activator);
    }
}
