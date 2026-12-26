package io.github.ike2117.wildycraft.forge;

import dev.architectury.hooks.item.tool.AxeItemHooks;
import io.github.ike2117.wildycraft.forge.mixin.BlockEntityTypeAccessor;
import io.github.ike2117.wildycraft.world.block.GielinorBlocks;
import io.github.ike2117.wildycraft.world.block.GielinorWood;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ComposterBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.WoodType;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.registries.RegisterEvent;

/**
 * What Forge has to be told about Gielinor's trees and woods. Stripping and composting are data files on NeoForge, which
 * {@code tools/gielinor/blocks.py} writes. Keep the two in step.
 */
final class ForgeWoods {
    private static final float COMPOST = 0.3F;

    private ForgeWoods() {
    }

    static void onSetup(FMLCommonSetupEvent event) {
        // Other mods write to the same tables, and setup runs for several mods at once.
        event.enqueueWork(ForgeWoods::register);
    }

    private static void register() {
        GielinorBlocks.LEAVES.forEach(leaves -> ComposterBlock.COMPOSTABLES.put(leaves.get().asItem(), COMPOST));
        GielinorBlocks.SAPLINGS.forEach(sapling -> ComposterBlock.COMPOSTABLES.put(sapling.get().asItem(), COMPOST));
        for (GielinorWood wood : GielinorWood.ALL) {
            AxeItemHooks.addStrippable(wood.log.get(), wood.strippedLog.get());
            AxeItemHooks.addStrippable(wood.wood.get(), wood.strippedWood.get());
        }
        GielinorWood.afterRegistration();
        allowSigns(BlockEntityType.SIGN, GielinorWood.signBlocks());
        allowSigns(BlockEntityType.HANGING_SIGN, GielinorWood.hangingSignBlocks());
    }

    /** Before the blocks are made: vanilla's lists of the kinds of wood. */
    static void onRegister(RegisterEvent event) {
        if (!event.getRegistryKey().equals(Registries.BLOCK)) {
            return;
        }
        for (GielinorWood wood : GielinorWood.ALL) {
            BlockSetType.register(wood.type().setType());
            WoodType.register(wood.type());
        }
    }

    private static void allowSigns(BlockEntityType<?> type, List<Block> signs) {
        BlockEntityTypeAccessor blocks = (BlockEntityTypeAccessor) type;
        Set<Block> all = new HashSet<>(blocks.wildycraft$getValidBlocks());
        all.addAll(signs);
        blocks.wildycraft$setValidBlocks(Set.copyOf(all));
    }
}
