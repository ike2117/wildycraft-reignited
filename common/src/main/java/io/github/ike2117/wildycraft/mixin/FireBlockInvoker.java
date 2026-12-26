package io.github.ike2117.wildycraft.mixin;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FireBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/**
 * How well a block burns. Invariant (all versions): fire looks both numbers up in tables of its own, which only
 * {@code setFlammable} writes to, and only vanilla calls it. The loaders ask the block first, but every block that is not told
 * otherwise answers with these tables.
 */
@Mixin(FireBlock.class)
public interface FireBlockInvoker {
    @Invoker("setFlammable")
    void wildycraft$setFlammable(Block block, int catches, int burnsAway);
}
