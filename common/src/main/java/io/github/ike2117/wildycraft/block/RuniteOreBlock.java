package io.github.ike2117.wildycraft.block;

import io.github.ike2117.wildycraft.advancement.WildyAdvancements;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** {@code BlockRuniteOre}: breaking it awards Expert Miner, like {@code onBlockHarvested}, in any game mode. */
public class RuniteOreBlock extends Block {
    public RuniteOreBlock(Properties properties) {
        super(properties);
    }

    @Override
    //? if >=1.20.5 {
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        WildyAdvancements.award(player, "expert_miner");
        return super.playerWillDestroy(level, pos, state, player);
    }
    //?} else {
    /*public void playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        WildyAdvancements.award(player, "expert_miner");
        super.playerWillDestroy(level, pos, state, player);
    }
    *///?}
}
