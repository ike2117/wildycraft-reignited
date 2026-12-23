package io.github.ike2117.wildycraft.client.equipment;

import io.github.ike2117.wildycraft.equipment.ScytheOfViturItem;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * The local player takes a scythe in hand or puts it away.
 *
 * <p>Vanilla restarts the attack cooldown on the client at once, but the attack speed of the new item only comes from
 * the server a few ticks later. Until then the cooldown runs at the old item's speed: with an empty hand before it, the
 * bar is more than half full when it falls back to start over at the scythe's. So this applies the new item's attack
 * speed right away. The server neither sees nor trusts it, and its own values replace these when they arrive.
 *
 * <p>During that cooldown the scythe rises into view like any other item. A swing ends that, as it must be seen.
 */
public final class ScytheSwitch {
    public static final ScytheSwitch INSTANCE = new ScytheSwitch();
    /** The most vanilla moves the hand per tick. */
    private static final float HAND_SPEED = 0.4F;
    /** By then a hand that was let go is back in its place, from however low. */
    private static final int RELEASE_TICKS = Mth.ceil(1.0F / HAND_SPEED);

    /**
     * How much farther than other items the scythe moves. Vanilla's way down hides an axe, but the scythe is so tall
     * that its blade would stay on screen, and appear and vanish in place.
     */
    public static final float TRAVEL = 2.5F;

    private @Nullable LocalPlayer player;
    private ItemStack held = ItemStack.EMPTY;
    private boolean rising;
    /** How far below its place the hand was drawn last, from 0 to 1, and for how many ticks it has been let go. */
    private float drop;
    private int released;

    private ScytheSwitch() {
    }

    /** Runs after every client tick, so after the player's own tick has restarted the cooldown. */
    public void tick(Minecraft mc) {
        LocalPlayer current = mc.player;
        if (current == null) {
            player = null;
            held = ItemStack.EMPTY;
            return;
        }
        if (!rising && !mc.isPaused() && released < RELEASE_TICKS) {
            released++;
        }
        follow(current);
    }

    /** Notices a new item in the player's hand. An attack in the tick of the swap asks for this ahead of the tick's end. */
    void follow(LocalPlayer current) {
        ItemStack now = current.getMainHandItem();
        boolean joined = current != player;
        if (!joined && ItemStack.isSameItem(held, now)) {
            return;
        }
        boolean scythe = ScytheOfViturItem.isScythe(now);
        // On joining, the server sends the attributes along with the items.
        if (!joined && (scythe || ScytheOfViturItem.isScythe(held))) {
            predictAttackSpeed(current, held, now);
        }
        player = current;
        held = now.copy();
        rising = scythe;
        drop = 0.0F;
    }

    private static void predictAttackSpeed(LocalPlayer player, ItemStack before, ItemStack now) {
        AttributeInstance speed = player.getAttribute(Attributes.ATTACK_SPEED);
        if (speed == null) {
            return;
        }
        for (AttributeModifier old : attackSpeed(before)) {
            remove(speed, old);
        }
        for (AttributeModifier added : attackSpeed(now)) {
            // The server may have been first.
            remove(speed, added);
            speed.addTransientModifier(added);
        }
    }

    private static void remove(AttributeInstance speed, AttributeModifier modifier) {
        //? if >=1.21 {
        speed.removeModifier(modifier.id());
        //?} else {
        /*speed.removeModifier(modifier.getId());
        *///?}
    }

    private static List<AttributeModifier> attackSpeed(ItemStack stack) {
        List<AttributeModifier> found = new ArrayList<>();
        //? if >=1.21 {
        stack.forEachModifier(EquipmentSlot.MAINHAND, (attribute, modifier) -> {
            if (attribute.equals(Attributes.ATTACK_SPEED)) {
                found.add(modifier);
            }
        });
        //?} else {
        /*found.addAll(stack.getAttributeModifiers(EquipmentSlot.MAINHAND).get(Attributes.ATTACK_SPEED));
        *///?}
        return found;
    }

    /** The local player swings: a scythe that is still rising comes up at once, at the hand's normal speed. */
    void release() {
        if (rising) {
            rising = false;
            released = 0;
        }
    }

    /**
     * How far below its place a held scythe is drawn, from 0 to 1, where vanilla wants {@code vanilla}. Vanilla lowers
     * the hand for every cooldown, which would hide most of a swing, so only the one from a switch counts.
     */
    public float drop(LocalPlayer owner, float vanilla, float partial) {
        if (rising && vanilla <= 0.0F && owner.getAttackStrengthScale(0.0F) >= 1.0F) {
            rising = false;
            drop = 0.0F;
        }
        if (rising) {
            drop = vanilla;
            return vanilla;
        }
        return Mth.clamp(drop - (released + partial) * HAND_SPEED, 0.0F, 1.0F);
    }
}
