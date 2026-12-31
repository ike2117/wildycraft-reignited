package io.github.ike2117.wildycraft.mixin;

import com.mojang.datafixers.util.Pair;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import java.util.List;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * What a pool of structure pieces draws from. Invariant (all versions): {@code templates} has every piece as many times as it weighs, and
 * draws are made from it alone. {@code rawTemplates} has each piece once with its weight, which is what the pool is saved as. The game only
 * fills both when it reads the pool, and has no event for adding to them. Threads that plan
 * villages may be reading either list, so replace a list and never change it.
 */
@Mixin(StructureTemplatePool.class)
public interface StructureTemplatePoolAccessor {
    @Accessor("templates")
    ObjectArrayList<StructurePoolElement> wildycraft$getTemplates();

    @Mutable
    @Accessor("templates")
    void wildycraft$setTemplates(ObjectArrayList<StructurePoolElement> pieces);

    @Accessor("rawTemplates")
    List<Pair<StructurePoolElement, Integer>> wildycraft$getRawTemplates();

    @Mutable
    @Accessor("rawTemplates")
    void wildycraft$setRawTemplates(List<Pair<StructurePoolElement, Integer>> pieces);
}
