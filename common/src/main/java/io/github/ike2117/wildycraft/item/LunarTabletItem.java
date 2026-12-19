package io.github.ike2117.wildycraft.item;

import io.github.ike2117.wildycraft.entity.TabletSpellEntity;
import io.github.ike2117.wildycraft.player.WildyPlayerState;
import io.github.ike2117.wildycraft.registry.ModEntities;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public final class LunarTabletItem extends TrailUseItem {
    public final LunarTabletType type;

    public LunarTabletItem(Properties properties, LunarTabletType type) {
        super(properties);
        this.type = type;
    }

    @Override
    void activate(Player player, ItemStack stack) {
        if (player.level().isClientSide()) return;
        var state = WildyPlayerState.of(player);
        int cooldown = switch (type) {
            case DISRUPTION_SHIELD -> state.disruptionCooldown();
            case VENGEANCE, VENGEANCE_OTHER, VENGEANCE_GROUP -> state.vengeanceCooldown();
            default -> 0;
        };
        if (cooldown != 0) {
            player.sendSystemMessage(Component.literal("Cooldown: " + cooldown / 20 + " seconds"));
            return;
        }
        TabletSpellEntity spell = new TabletSpellEntity(ModEntities.TABLET_SPELL.get(), player.level());
        spell.setTablet(type);
        spell.launch(player);
        if (!player.isCreative()) stack.shrink(1);
    }
}
