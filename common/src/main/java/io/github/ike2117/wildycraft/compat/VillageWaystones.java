package io.github.ike2117.wildycraft.compat;

import com.mojang.datafixers.util.Pair;
import io.github.ike2117.wildycraft.WildycraftMod;
import io.github.ike2117.wildycraft.mixin.StructureTemplatePoolAccessor;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
//? if >=26.1 {
import net.minecraft.resources.Identifier;
//?} else {
/*import net.minecraft.resources.ResourceLocation;
*///?}
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import org.jetbrains.annotations.Nullable;

/**
 * Waystones in the villages of Gielinor, as often as in vanilla's. When a server starts, the Waystones mod adds a building of its own to the houses
 * of vanilla's villages, if its settings say so. {@link #follow} then gives the villages of Misthalin whatever those of vanilla's plains got.
 *
 * <p>If that mod is set to put one in every village, it looks for a pool named {@code waystones:village/misthalin/waystones} by itself, which is in our
 * data for that. Nothing here needs the mod.
 */
public final class VillageWaystones {
    private static final String PLAINS = "minecraft:village/plains/houses";
    private static final String MISTHALIN = WildycraftMod.MOD_ID + ":village/misthalin/houses";
    /** In the name that a piece prints, which is all that every version of the game tells about where it is from. */
    private static final String BUILDING = "[" + WaystonesRule.MOD_ID + ":village/";

    private VillageWaystones() {
    }

    public static boolean isWaystone(StructurePoolElement piece) {
        return piece.toString().contains(BUILDING);
    }

    /** To be called after that mod has seen the same event. Calling it again only adds what is still missing. Returns whether there are any. */
    public static boolean follow(MinecraftServer server) {
        StructureTemplatePool plains = pool(server, PLAINS);
        StructureTemplatePool misthalin = pool(server, MISTHALIN);
        if (plains == null || misthalin == null) {
            WildycraftMod.LOGGER.error("There are no houses for waystones to follow: {} is {} and {} is {}", PLAINS, plains, MISTHALIN, misthalin);
            return false;
        }
        List<StructurePoolElement> theirs = waystones(plains);
        int had = waystones(misthalin).size();
        if (had < theirs.size()) {
            add((StructureTemplatePoolAccessor) misthalin, theirs.subList(had, theirs.size()));
        }
        return !theirs.isEmpty();
    }

    /** Each as many times as it weighs. */
    private static List<StructurePoolElement> waystones(StructureTemplatePool pool) {
        return ((StructureTemplatePoolAccessor) pool).wildycraft$getTemplates().stream().filter(VillageWaystones::isWaystone).toList();
    }

    /** Puts new lists in place of the old ones, as other threads may be drawing pieces for villages from those. */
    private static void add(StructureTemplatePoolAccessor pool, List<StructurePoolElement> added) {
        ObjectArrayList<StructurePoolElement> drawn = new ObjectArrayList<>(pool.wildycraft$getTemplates());
        drawn.addAll(added);
        List<Pair<StructurePoolElement, Integer>> weighed = new ArrayList<>(pool.wildycraft$getRawTemplates());
        added.forEach(piece -> weighed.add(Pair.of(piece, 1)));
        pool.wildycraft$setTemplates(drawn);
        pool.wildycraft$setRawTemplates(weighed);
    }

    @Nullable
    private static StructureTemplatePool pool(MinecraftServer server, String id) {
        //? if >=26.1 {
        Registry<StructureTemplatePool> pools = server.registryAccess().lookupOrThrow(Registries.TEMPLATE_POOL);
        return pools.getOptional(Identifier.parse(id)).orElse(null);
        //?} elif >=1.21 {
        /*Registry<StructureTemplatePool> pools = server.registryAccess().registryOrThrow(Registries.TEMPLATE_POOL);
        return pools.getOptional(ResourceLocation.parse(id)).orElse(null);
        *///?} else {
        /*Registry<StructureTemplatePool> pools = server.registryAccess().registryOrThrow(Registries.TEMPLATE_POOL);
        return pools.getOptional(new ResourceLocation(id)).orElse(null);
        *///?}
    }
}
