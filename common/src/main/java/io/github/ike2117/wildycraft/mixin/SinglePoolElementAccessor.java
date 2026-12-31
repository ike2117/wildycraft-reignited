package io.github.ike2117.wildycraft.mixin;

import com.mojang.datafixers.util.Either;
//? if >=26.1 {
import net.minecraft.resources.Identifier;
//?} else {
/*import net.minecraft.resources.ResourceLocation;
*///?}
import net.minecraft.world.level.levelgen.structure.pools.SinglePoolElement;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * Which template a piece of a village is built from. Invariant (all versions): {@code template} has its name, or the template itself if it was given
 * directly, and never changes. Only the newest version has something public that tells the name.
 */
@Mixin(SinglePoolElement.class)
public interface SinglePoolElementAccessor {
    //? if >=26.1 {
    @Accessor("template")
    Either<Identifier, StructureTemplate> wildycraft$getTemplate();
    //?} else {
    /*@Accessor("template")
    Either<ResourceLocation, StructureTemplate> wildycraft$getTemplate();
    *///?}
}
