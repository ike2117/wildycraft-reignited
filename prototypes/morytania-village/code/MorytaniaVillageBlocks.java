package io.github.ike2117.wildycraft.neoforge.prototype;

import dev.architectury.registry.registries.DeferredRegister;
import io.github.ike2117.wildycraft.WildycraftMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;

/** Prototype only: the weathered boards of Canifis, whose pictures blocks.py paints. They are ordinary blocks that one can break. */
public final class MorytaniaVillageBlocks {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(WildycraftMod.MOD_ID, Registries.BLOCK);
    private static final String BOARDS = "morytania_proto_boards";

    private MorytaniaVillageBlocks() {
    }

    public static void register() {
        BLOCKS.register(BOARDS, () -> new Block(properties(BOARDS)));
        BLOCKS.register(BOARDS + "_rising", () -> new Block(properties(BOARDS + "_rising")));
        BLOCKS.register(BOARDS + "_falling", () -> new Block(properties(BOARDS + "_falling")));
        BLOCKS.register(BOARDS + "_stairs", () -> new StairBlock(Blocks.OAK_PLANKS.defaultBlockState(), properties(BOARDS + "_stairs")));
        BLOCKS.register(BOARDS + "_fence", () -> new FenceBlock(properties(BOARDS + "_fence")));
        BLOCKS.register();
    }

    private static BlockBehaviour.Properties properties(String id) {
        return BlockBehaviour.Properties.of().strength(2, 3).sound(SoundType.WOOD).setId(ResourceKey.create(Registries.BLOCK, WildycraftMod.id(id)));
    }
}
