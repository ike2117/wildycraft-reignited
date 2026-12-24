package io.github.ike2117.wildycraft.client.equipment;

import io.github.ike2117.wildycraft.compat.ServerCompat;
import io.github.ike2117.wildycraft.equipment.EquipmentContent;
import io.github.ike2117.wildycraft.equipment.ScytheCombat;
import io.github.ike2117.wildycraft.equipment.ScytheOfViturItem;
import io.github.ike2117.wildycraft.equipment.net.ScytheSwingPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.EntityBoundSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/** One reusable motion per swinging player. Only a server-confirmed hit leaves a trail, once the blade connects. */
public final class ScytheAnimations {
    public static final ScytheAnimations INSTANCE = new ScytheAnimations();
    /** Clicks at nothing this soon after a swing began belong to it, in ticks of a swing at normal speed. */
    private static final float SAME_SWING_TIME = 3.0F;
    /** The fastest Minecraft plays any sound. */
    private static final float MAX_PITCH = 2.0F;
    /** The server refuses some attacks without a word, so the wait for its reports has to end. */
    private static final int CONFIRMATION_TICKS = 100;
    private final SwingSlot[] slots = new SwingSlot[128];
    private final ScytheSwingPose cutShort = new ScytheSwingPose();
    private @Nullable ClientLevel level;
    /** The local player's attacks that are on screen already but that the server has not reported yet. */
    private int unconfirmed;
    private int confirmationTicks;

    private ScytheAnimations() {
        for (int i = 0; i < slots.length; i++) {
            slots[i] = new SwingSlot();
        }
    }

    private void changeLevel(@Nullable ClientLevel current) {
        if (current != level) {
            for (SwingSlot slot : slots) {
                slot.end();
            }
            unconfirmed = 0;
            ScytheSlashRenderer.INSTANCE.clear();
            level = current;
        }
    }

    /** The server reports that a player's swing began (no hits), or that its blade connected and hit something. */
    void onServerSwing(ScytheSwingPayload payload) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel current = mc.level;
        if (current == null || !(current.getEntity(payload.entityId()) instanceof Player player)
                || payload.hitCount() < 0 || payload.hitCount() > 3 || !Float.isFinite(payload.yaw())
                || !Float.isFinite(payload.pitch()) || payload.impactTicks() < 1
                || payload.impactTicks() > ScytheCombat.IMPACT_TICKS) {
            return;
        }
        SwingSlot running = running(player);
        if (payload.hitCount() > 0) {
            // These hits have landed, even if the player has put the scythe away since.
            connect(player, payload, running);
        } else if (!holdsScythe(player)) {
            return;
        } else if (player != mc.player) {
            swing(player, true, payload.impactTicks());
        } else if (unconfirmed > 0) {
            // Already shown at the click. A fast swing can even be over by now, and must not run again.
            unconfirmed--;
            if (running != null) {
                running.impactTicks = payload.impactTicks();
            }
        } else if (running == null) {
            swing(player, true, payload.impactTicks());
        }
    }

    private void connect(Player player, ScytheSwingPayload payload, @Nullable SwingSlot running) {
        SwingSlot shown = running;
        if (shown == null && player != Minecraft.getInstance().player && holdsScythe(player)) {
            // Someone who came into view in the middle of a swing joins it at the impact.
            shown = begin(player, false, payload.impactTicks());
            shown.age = payload.impactTicks();
        }
        ScytheSlashRenderer.INSTANCE.start(player, payload, shown == null ? ScytheCombat.IMPACT_TICKS : shown.time(0));
    }

    /**
     * Swings the local player's scythe before the server answers, for an attack or for a click at nothing. Returns
     * whether that began a new motion: an attack is never cut short before it lands, and quick clicks share one swing.
     */
    boolean predict(Player player, boolean attack) {
        if (!holdsScythe(player)) {
            return false;
        }
        SwingSlot running = running(player);
        if (running != null && (running.isAttacking() || !attack && running.time(0) <= SAME_SWING_TIME)) {
            return false;
        }
        if (player instanceof LocalPlayer local) {
            // Swinging in the tick the scythe came out: at its own speed, not at that of the item before it.
            ScytheSwitch.INSTANCE.follow(local);
        }
        if (attack) {
            unconfirmed++;
            confirmationTicks = CONFIRMATION_TICKS;
        }
        swing(player, attack, ScytheCombat.impactTicks(player));
        return true;
    }

    /** Whether an attack of this player is on its way to its target; the server ignores further ones until it lands. */
    public boolean isAttacking(@Nullable Player player) {
        SwingSlot running = player == null ? null : running(player);
        return running != null && running.isAttacking();
    }

    private static boolean holdsScythe(Player player) {
        return player.isAlive() && ScytheOfViturItem.isScythe(player.getMainHandItem());
    }

    private @Nullable SwingSlot running(Player player) {
        changeLevel(Minecraft.getInstance().level);
        for (SwingSlot slot : slots) {
            if (slot.player == player) {
                return slot.interrupted(player) ? null : slot;
            }
        }
        return null;
    }

    /**
     * Every new motion makes the sound, on each client that sees it. Its peak is at the impact, so it starts now, and
     * the pitch brings the peak forward for a faster swing. Minecraft plays nothing above twice the speed: then the
     * sound stays at that, and its peak comes up to three ticks after the hit.
     */
    private void swing(Player player, boolean attack, int impactTicks) {
        SwingSlot slot = begin(player, attack, impactTicks);
        slot.sound = new EntityBoundSoundInstance(EquipmentContent.SCYTHE_SWEEP_SOUND.get(), player.getSoundSource(),
                1.0F, Math.min(MAX_PITCH, ScytheCombat.pace(impactTicks)), player, player.getRandom().nextLong());
        Minecraft.getInstance().getSoundManager().play(slot.sound);
    }

    /** Replaces the player's motion if there is one, otherwise takes a free slot or the oldest motion's. */
    private SwingSlot begin(Player player, boolean attack, int impactTicks) {
        SwingSlot next = slots[0];
        for (SwingSlot slot : slots) {
            if (slot.player == player) {
                next = slot;
                break;
            }
            if (next.player != null && (slot.player == null || slot.age > next.age)) {
                next = slot;
            }
        }
        // Cut short again before it left the pose of the swing before it, a motion passes that one on.
        float from = next.player != player || next.interrupted(player) ? 0
                : next.time(0) < SAME_SWING_TIME / 2 ? next.from : next.time(0);
        next.end();
        if (player == Minecraft.getInstance().player) {
            ScytheSwitch.INSTANCE.release();
        }
        next.player = player;
        next.weapon = player.getMainHandItem().getItem();
        next.hotbarSlot = ServerCompat.selectedSlot(player);
        next.attack = attack;
        next.from = from;
        next.age = 0;
        next.impactTicks = impactTicks;
        return next;
    }

    public void tick(Minecraft mc) {
        ClientLevel current = mc.level;
        changeLevel(current);
        ScytheDrops.INSTANCE.tick(mc);
        if (current == null || mc.isPaused()) {
            return;
        }
        if (unconfirmed > 0 && --confirmationTicks <= 0) {
            unconfirmed = 0;
        }
        for (SwingSlot slot : slots) {
            if (slot.player == null) {
                continue;
            }
            if (slot.interrupted(slot.player)) {
                // Before this tick counts, or a swing cut short in its last one would pass for one that landed.
                slot.end();
                continue;
            }
            slot.age++;
            if (slot.time(0) >= ScytheSwingPose.DURATION) {
                slot.end();
            }
        }
        ScytheSlashRenderer.INSTANCE.tick();
    }

    /** The pose of a player's body, which vanilla keeps to itself while the player lies, swims or flies. */
    public void sample(Object entity, float partial, ScytheSwingPose pose) {
        if (!(entity instanceof Player player) || !ScytheOfViturItem.isScythe(player.getMainHandItem())
                || !isUpright(player, partial)) {
            pose.clear();
            return;
        }
        pose(player, running(player), partial, pose);
    }

    /**
     * The first-person pose of a scythe that is on screen. During a hotbar change that is still the old item, which the
     * player no longer holds: it stays at rest while vanilla lowers it out of view.
     */
    public void sampleHand(Player player, ItemStack shown, float partial, ScytheSwingPose pose) {
        pose(player, isHeld(player, shown) ? running(player) : null, partial, pose);
    }

    /** Whether the scythe on screen is still the one in the main hand; its durability may lag behind. */
    public static boolean isHeld(Player player, ItemStack shown) {
        return player.getMainHandItem().is(shown.getItem());
    }

    /** A swing that cut another one short takes over from the pose of that one, instead of jumping back to rest first. */
    private void pose(Player player, @Nullable SwingSlot swing, float partial, ScytheSwingPose pose) {
        boolean right = player.getMainArm() == HumanoidArm.RIGHT;
        float speed = player.walkAnimation.speed(partial);
        float time = swing == null ? 0 : swing.time(partial);
        pose.set(time, right, speed);
        if (swing != null && swing.from > 0 && time < SAME_SWING_TIME) {
            cutShort.set(swing.from, right, speed);
            pose.blend(cutShort, 1 - time / SAME_SWING_TIME);
        }
    }

    private static boolean isUpright(Player player, float partial) {
        return player.isAlive() && !player.isSleeping() && !player.isFallFlying() && !player.isAutoSpinAttack()
                && !player.isVisuallySwimming() && player.getSwimAmount(partial) <= 0;
    }

    private static final class SwingSlot {
        private @Nullable Player player;
        private @Nullable Item weapon;
        /** Only the local player's is known; other players keep the default. */
        private int hotbarSlot;
        private int age;
        private int impactTicks = ScytheCombat.IMPACT_TICKS;
        private boolean attack;
        /** How far the motion was that this one cut short, or 0. */
        private float from;
        private @Nullable SoundInstance sound;

        private boolean isAttacking() {
            return attack && age < impactTicks;
        }

        /** How far the motion is, in ticks of a swing at normal speed. */
        private float time(float partial) {
            return (age + partial) * ScytheCombat.pace(impactTicks);
        }

        /** Frees the slot. A swing that ends before its impact is not heard either. */
        private void end() {
            if (sound != null && age < impactTicks) {
                Minecraft.getInstance().getSoundManager().stop(sound);
            }
            sound = null;
            player = null;
        }

        /** Whether the swinging player died, left, or put the weapon away. */
        private boolean interrupted(Player swinging) {
            return !swinging.isAlive() || swinging.isRemoved() || weapon == null
                    || !swinging.getMainHandItem().is(weapon) || ServerCompat.selectedSlot(swinging) != hotbarSlot;
        }
    }
}
