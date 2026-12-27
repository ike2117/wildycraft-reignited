package io.github.ike2117.wildycraft.forge.mixin;

import java.util.Set;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * Lets vanilla's signs hold their text in signs of other woods. Forge for 1.20.1 has no event for it; NeoForge does.
 *
 * <p>Invariant (1.20.1): {@code validBlocks} only answers whether a block may have this kind of block entity, and is read
 * from the first loaded world on. It is set once, during the setup of mods.
 */
@Mixin(BlockEntityType.class)
public interface BlockEntityTypeAccessor {
    @Accessor("validBlocks")
    Set<Block> wildycraft$getValidBlocks();

    @Accessor("validBlocks")
    @Mutable
    @Final
    void wildycraft$setValidBlocks(Set<Block> blocks);
}
