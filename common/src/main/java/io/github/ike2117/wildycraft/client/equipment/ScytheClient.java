package io.github.ike2117.wildycraft.client.equipment;

//? if <26.1 {
/*import dev.architectury.event.EventResult;
*///?}
import dev.architectury.event.events.common.InteractionEvent;
import io.github.ike2117.wildycraft.equipment.ScytheOfViturItem;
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
    }

    /** An attack of any player on this side that nothing here refuses; true if it is a scythe's, which only the server lands. */
    public static boolean attack(Player player) {
        if (!isLocal(player) || player.isAutoSpinAttack() || !ScytheOfViturItem.isScythe(player.getMainHandItem())) {
            return false;
        }
        swing(player, true);
        return true;
    }

    /** An attack that came to nothing on this side: the scythe swings as at the air. The server shows that to others itself. */
    public static void refused(Player player) {
        swing(player, false);
    }

    /** In single player the server's own copy of the player runs the same code. */
    private static boolean isLocal(Player player) {
        return player == Minecraft.getInstance().player;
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
        return isLocal(player) && !player.isSpectator()
                && !player.isAutoSpinAttack() && ScytheAnimations.INSTANCE.predict(player, attack);
    }
}
