package io.github.ike2117.wildycraft.client.equipment;

import dev.architectury.event.EventResult;
import dev.architectury.event.events.common.InteractionEvent;
import dev.architectury.event.events.common.PlayerEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
//? if >=26.1 {
import net.minecraft.world.InteractionResult;
//?}
import net.minecraft.world.entity.player.Player;

/** Shows the local player's swings at once, instead of after a round trip to the server. */
public final class ScytheClient {
    private ScytheClient() {
    }

    public static void init() {
        EquipmentClientNetwork.register(ScytheAnimations.INSTANCE::onServerSwing);
        InteractionEvent.CLIENT_LEFT_CLICK_AIR.register(ScytheClient::miss);
        InteractionEvent.LEFT_CLICK_BLOCK.register((player, hand, pos, face) -> {
            miss(player, hand);
            //? if >=26.1 {
            return InteractionResult.PASS;
            //?} else {
            /*return EventResult.pass();
            *///?}
        });
        // Fired on both sides; the server's own copy of the player is not the local one. An attack always uses the main
        // hand, but on Forge and NeoForge this event names the hand that last used an item, such as a raised shield.
        PlayerEvent.ATTACK_ENTITY.register((player, level, target, hand, hit) -> {
            swing(player, true);
            return EventResult.pass();
        });
    }

    /**
     * Whether the attack key should do nothing for now: until an attack lands, the server ignores any other, so a click
     * would only restart the swing and the cooldown on this client. The loaders' click events ask this.
     */
    public static boolean ignoresAttackKey() {
        return ScytheAnimations.INSTANCE.isAttacking(Minecraft.getInstance().player);
    }

    /** The server learns of an attack from vanilla, but of a swing that hits no entity only from here. */
    private static void miss(Player player, InteractionHand hand) {
        if (hand == InteractionHand.MAIN_HAND && swing(player, false)) {
            EquipmentClientNetwork.sendMiss();
        }
    }

    /** Returns whether this began a new swing of the local player's scythe. */
    private static boolean swing(Player player, boolean attack) {
        return player == Minecraft.getInstance().player && !player.isSpectator()
                && !player.isAutoSpinAttack() && ScytheAnimations.INSTANCE.predict(player, attack);
    }
}
