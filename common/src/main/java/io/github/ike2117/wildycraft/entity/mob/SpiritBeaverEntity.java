package io.github.ike2117.wildycraft.entity.mob;

import io.github.ike2117.wildycraft.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

public final class SpiritBeaverEntity extends WildyFamiliarEntity {
    public SpiritBeaverEntity(EntityType<? extends SpiritBeaverEntity> type, Level level) {
        super(type, level, ModItems.MULTICHOP_SCROLL, 100, 0);
    }

    public static AttributeSupplier.Builder attributes() {
        return stats(200, 12);
    }

    @Override
    public void tick() {
        super.tick();
        if (level() instanceof ServerLevel server && random.nextInt(1000) == 0) {
            //? if >=1.21.2 {
            spawnAtLocation(server, Items.OAK_LOG);
            //?} else {
            /*spawnAtLocation(Items.OAK_LOG);
            *///?}
        }
    }

    @Override
    protected boolean cast(ServerLevel level, Player owner) {
        var center = blockPosition();
        for (var pos : BlockPos.betweenClosed(center.offset(-4, 0, -4), center.offset(4, 4, 4))) {
            var state = level.getBlockState(pos);
            if (state.ignitedByLava() && state.getSoundType() == net.minecraft.world.level.block.SoundType.WOOD
                    && !state.hasBlockEntity() && level.mayInteract(owner, pos)) level.destroyBlock(pos, true, owner);
        }
        return true;
    }

    @Override
    protected void openInventory(Player player) {
        player.openMenu(new SimpleMenuProvider((id, inventory, owner) ->
                new CraftingMenu(id, inventory, ContainerLevelAccess.create(level(), blockPosition())) {
                    @Override
                    public boolean stillValid(Player user) {
                        return isAlive() && isOwnedBy(user) && distanceToSqr(user) <= 64;
                    }
                }, getDisplayName()));
    }
}
