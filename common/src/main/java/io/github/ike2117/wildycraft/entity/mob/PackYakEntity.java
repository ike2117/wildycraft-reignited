package io.github.ike2117.wildycraft.entity.mob;

import io.github.ike2117.wildycraft.registry.ModItems;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

public final class PackYakEntity extends WildyFamiliarEntity {
    public PackYakEntity(EntityType<? extends PackYakEntity> type, Level level) {
        super(type, level, ModItems.WINTER_STORAGE_SCROLL, 100, 27);
    }

    public static AttributeSupplier.Builder attributes() {
        return stats(3000, 12);
    }

    @Override
    protected boolean cast(ServerLevel level, Player owner) {
        var bank = owner.getEnderChestInventory();
        if (cargo.isEmpty()) {
            owner.sendSystemMessage(Component.literal("Your Pack Yak has no items to bank."));
            return false;
        }
        for (int slot = 0; slot < bank.getContainerSize(); ++slot) {
            if (!bank.getItem(slot).isEmpty()) continue;
            for (int i = 0; i < cargo.getContainerSize(); ++i) {
                if (cargo.getItem(i).isEmpty()) continue;
                bank.setItem(slot, cargo.removeItemNoUpdate(i));
                cargo.setChanged();
                return true;
            }
        }
        owner.sendSystemMessage(Component.literal("Your Ender Chest is full."));
        return false;
    }
}
