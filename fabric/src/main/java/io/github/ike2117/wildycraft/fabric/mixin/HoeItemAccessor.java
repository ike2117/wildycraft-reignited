package io.github.ike2117.wildycraft.fabric.mixin;

import com.mojang.datafixers.util.Pair;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Predicate;
import net.minecraft.world.item.HoeItem;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Vanilla's table of blocks a hoe tills, which Gielinor Soil joins (Forge and NeoForge till it in their own soil block). */
@Mixin(HoeItem.class)
public interface HoeItemAccessor {
    @Accessor("TILLABLES")
    static Map<Block, Pair<Predicate<UseOnContext>, Consumer<UseOnContext>>> wildycraft$tillables() {
        throw new AssertionError();
    }
}
