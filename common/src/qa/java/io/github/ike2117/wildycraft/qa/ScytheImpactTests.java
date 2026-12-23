package io.github.ike2117.wildycraft.qa;

import dev.architectury.event.events.common.TickEvent;
import io.github.ike2117.wildycraft.client.equipment.ScytheAnimations;
import io.github.ike2117.wildycraft.client.equipment.ScytheDrops;
import io.github.ike2117.wildycraft.equipment.EquipmentContent;
import io.github.ike2117.wildycraft.equipment.ScytheCombat;
import io.github.ike2117.wildycraft.equipment.ScytheSwinger;
import io.github.ike2117.wildycraft.mixin.LivingEntityAccessor;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundEventListener;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;

/** A click starts the swing; the hits land {@link ScytheCombat#IMPACT_TICKS} later, or not at all. */
final class ScytheImpactTests {
    private static final int IMPACT = ScytheCombat.IMPACT_TICKS;
    private static final double Y = EquipmentTests.Y;

    private ScytheImpactTests() {
    }

    static void impact(QaContext q) {
        PrayerTests.setup(q, 99, 99);
        q.gameMode(GameType.SURVIVAL);
        Difficulty original = q.server(() -> q.level().getDifficulty());
        EquipmentTests.difficulty(q, Difficulty.NORMAL);
        double originalCrit = EquipmentTests.apothicCritBase(q, 0.0);
        try {
            q.input.hold(EquipmentTests.SCYTHE);
            tooltip(q);
            waits(q);
            judgedAtClick(q);
            noHit(q);
            reach(q);
            fakePlayer(q);
            clicks(q);
            speeds(q);
            otherDimension(q);
        } finally {
            attackSpeed(q, 0.5);
            EquipmentTests.apothicCritBase(q, originalCrit);
            q.discardMobs();
            EquipmentTests.difficulty(q, original);
        }
    }

    private static void tooltip(QaContext q) {
        List<String> lines = PrayerItemTests.tooltipLines(q, q.client(() -> q.mc.player.getMainHandItem().copy()));
        q.note("tooltip: " + lines);
        QaContext.equal(lines.subList(1, 3), List.of("Hits up to 3 times", "Two-handed"), "the scythe's own tooltip");
        QaContext.check(lines.stream().noneMatch(line -> line.contains("tooltip.")), "untranslated tooltip in " + lines);
    }

    private static LivingEntity husk(QaContext q) {
        return EquipmentTests.spawn(q, EntityType.HUSK, 0.5, 2.5);
    }

    private static boolean pending(QaContext q) {
        return ((ScytheSwinger) q.player()).wildycraft$getSwing() != null;
    }

    private static int charge(QaContext q) {
        return ((LivingEntityAccessor) q.player()).wildycraft$getAttackCharge();
    }

    // ---- Rules, step by step in one server task ----

    /** Nothing happens before the impact, further attacks are ignored, and the charge counts from the click. */
    private static void waits(QaContext q) {
        EquipmentTests.charged(q, () -> {
            LivingEntity ravager = EquipmentTests.spawn(q, EntityType.RAVAGER, 0.5, 2.5);
            LivingEntity husk = husk(q);
            ItemStack scythe = q.player().getMainHandItem();
            scythe.setDamageValue(0);
            q.player().attack(ravager);
            QaContext.equal(charge(q), 0, "attack charge after the click");
            for (int i = 1; i < IMPACT; i++) {
                EquipmentTests.connect(q, 1);
                q.player().attack(i % 2 == 0 ? ravager : husk);
                EquipmentTests.lost(ravager, 0.0, "ravager " + i + " ticks after the click");
                QaContext.check(ravager.hurtTime == 0 && ravager.getDeltaMovement().length() < 0.001, "a hit showed early");
                QaContext.equal(scythe.getDamageValue(), 0, "durability used before the impact");
            }
            EquipmentTests.connect(q, 1);
            EquipmentTests.lost(ravager, 70.0, "ravager at the impact");
            EquipmentTests.lost(husk, 0.0, "husk attacked during the swing");
            QaContext.check(ravager.hurtTime > 0, "the ravager should flash red");
            QaContext.equal(scythe.getDamageValue(), 1, "durability used by the swing");
            QaContext.equal(charge(q), IMPACT, "attack charge at the impact");
            EquipmentTests.connect(q, 2 * IMPACT);
            EquipmentTests.lost(ravager, 70.0, "ravager long after the impact");
            EquipmentTests.discard(ravager, husk);
        });
    }

    /** Crits and sprint hits go by the click, whatever the player does until the impact. */
    private static void judgedAtClick(QaContext q) {
        swing(q, player -> airborne(player, true), player -> airborne(player, false), 60.0, "a jump crit that has landed");
        swing(q, player -> { }, player -> airborne(player, true), 40.0, "a click before the jump");
        EquipmentTests.charged(q, () -> airborne(q.player(), false));
        double standing = swing(q, player -> { }, player -> player.setSprinting(true), 40.0, "a sprint after the click");
        q.server(() -> {
            QaContext.check(q.player().isSprinting(), "a sprint begun after the click should go on");
            q.player().setSprinting(false);
        });
        double sprinting = swing(q, player -> player.setSprinting(true), player -> player.setSprinting(false), 40.0,
                "a sprint before the click");
        QaContext.check(sprinting > standing + 0.1, "a sprinting click should knock farther: " + sprinting + " against " + standing);
        q.server(() -> QaContext.check(!q.player().isSprinting(), "a sprint that ended should stay over"));
        EquipmentTests.charged(q, () -> {
            LivingEntity husk = husk(q);
            q.player().resetAttackStrengthTicker();
            q.player().attack(husk);
            ((LivingEntityAccessor) q.player()).wildycraft$setAttackCharge(EquipmentTests.CHARGE);
            EquipmentTests.connect(q, IMPACT);
            QaContext.check(EquipmentTests.HEALTH - husk.getHealth() < 8.2F, "a weak click should stay weak");
            EquipmentTests.discard(husk);
        });
    }

    private static void airborne(ServerPlayer player, boolean airborne) {
        player.setOnGround(!airborne);
        player.fallDistance = airborne ? 1 : 0;
    }

    /** Swings at a husk with one stance at the click and another at the impact; returns the knockback. */
    private static double swing(QaContext q, Consumer<ServerPlayer> click, Consumer<ServerPlayer> impact, double damage, String what) {
        double[] knockback = {0.0};
        EquipmentTests.charged(q, () -> {
            LivingEntity husk = husk(q);
            click.accept(q.player());
            q.player().attack(husk);
            impact.accept(q.player());
            EquipmentTests.connect(q, IMPACT);
            airborne(q.player(), false);
            EquipmentTests.lost(husk, damage, "damage for " + what);
            knockback[0] = husk.getDeltaMovement().horizontalDistance();
            EquipmentTests.discard(husk);
        });
        return knockback[0];
    }

    /** Whatever ends a swing halfway ends it for good, even if it is undone before the impact. */
    private static void noHit(QaContext q) {
        interrupted(q, "a dead attacker", husk -> {
            float health = q.player().getHealth();
            q.player().setHealth(0.0F);
            return () -> q.player().setHealth(health);
        });
        interrupted(q, "another hotbar slot", husk -> {
            select(q.player(), 1);
            return () -> select(q.player(), 0);
        });
        ItemStack[] scythe = {ItemStack.EMPTY};
        interrupted(q, "another scythe", husk -> {
            scythe[0] = q.player().getMainHandItem();
            q.player().setItemSlot(EquipmentSlot.MAINHAND, scythe[0].copy());
            return () -> q.player().setItemSlot(EquipmentSlot.MAINHAND, scythe[0]);
        });
        interrupted(q, "an empty hand", husk -> {
            scythe[0] = q.player().getMainHandItem();
            q.player().setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
            return () -> q.player().setItemSlot(EquipmentSlot.MAINHAND, scythe[0]);
        });
        interrupted(q, "a dead target", husk -> {
            husk.setHealth(0.0F);
            return () -> husk.setHealth(EquipmentTests.HEALTH);
        });
        interrupted(q, "a target that is gone", husk -> {
            husk.discard();
            return () -> { };
        });
    }

    private interface Interruption {
        /** Interrupts the swing and returns how to undo that. */
        Runnable run(LivingEntity target);
    }

    private static void interrupted(QaContext q, String what, Interruption interruption) {
        EquipmentTests.charged(q, () -> {
            LivingEntity husk = husk(q);
            q.player().attack(husk);
            EquipmentTests.connect(q, IMPACT / 2);
            QaContext.check(pending(q), "the swing should be under way before " + what);
            Runnable undo = interruption.run(husk);
            try {
                EquipmentTests.connect(q, 1);
            } finally {
                undo.run();
            }
            QaContext.check(!pending(q), what + " should end the swing");
            EquipmentTests.connect(q, IMPACT);
            EquipmentTests.lost(husk, 0.0, "husk of a swing ended by " + what);
            EquipmentTests.discard(husk);
        });
    }

    private static void select(ServerPlayer player, int slot) {
        //? if >=26.1 {
        player.getInventory().setSelectedSlot(slot);
        //?} else {
        /*player.getInventory().selected = slot;
        *///?}
    }

    /** A target may step back a little during the swing, but not walk away from it. */
    private static void reach(QaContext q) {
        moved(q, 4.8, 40.0);
        moved(q, 7.0, 0.0);
    }

    private static void moved(QaContext q, double z, double damage) {
        EquipmentTests.charged(q, () -> {
            LivingEntity husk = husk(q);
            q.player().attack(husk);
            husk.setPos(0.5, Y, z);
            EquipmentTests.connect(q, IMPACT);
            EquipmentTests.lost(husk, damage, "husk that moved to z = " + z);
            QaContext.check(!pending(q), "a swing out of reach should be over");
            EquipmentTests.discard(husk);
        });
    }

    /** A player that never ticks would wait forever, so it hits at once. */
    private static void fakePlayer(QaContext q) {
        q.server(() -> {
            ServerPlayer fake = new ScytheRuleTests.Stranger(q);
            fake.setPos(0.5, Y, 0.5);
            fake.setItemSlot(EquipmentSlot.MAINHAND, q.player().getMainHandItem().copy());
            LivingEntity husk = husk(q);
            fake.attack(husk);
            QaContext.check(husk.getHealth() < EquipmentTests.HEALTH, "a fake player should hit at once");
            QaContext.check(((ScytheSwinger) fake).wildycraft$getSwing() == null, "a fake player's swing should be over");
            EquipmentTests.discard(husk);
        });
    }

    // ---- Real clicks, in real time ----

    /** When things happened, in server ticks; -1 for not yet. Only the server thread writes the first two. */
    private static final class Timeline {
        private volatile long swing = -1;
        private volatile long hit = -1;
        private volatile int sounds;
        private volatile boolean soundAfterHit;
        private volatile float pitch;
    }

    /** The swing and its sound start with the click; the hit comes 8 ticks later and further clicks change nothing. */
    private static void clicks(QaContext q) {
        LivingEntity ravager = q.server(() -> EquipmentTests.spawn(q, EntityType.RAVAGER, 0.5, 3.0));
        q.input.aim(ravager);
        q.ticks(EquipmentTests.CHARGE);
        Timeline time = new Timeline();
        TickEvent.Server watcher = server -> watch(q, ravager, time, EquipmentTests.HEALTH);
        SoundEventListener listener = listener(time);
        q.server(() -> {
            TickEvent.SERVER_POST.register(watcher);
        });
        q.client(() -> q.mc.getSoundManager().addListener(listener));
        try {
            q.input.attack();
            QaContext.check(q.client(() -> ScytheAnimations.INSTANCE.isAttacking(q.mc.player)), "the swing should start at once");
            q.client(() -> QaContext.equal(ScytheDrops.INSTANCE.countFor(ravager.getId()), 0, "drops before the impact"));
            q.input.attack();
            q.waitServer("the blade to connect", 20, () -> time.hit >= 0);
            q.ticks(3);
            q.server(() -> EquipmentTests.lost(ravager, 70.0, "ravager under fast clicks"));
            long wait = time.hit - time.swing;
            QaContext.check(wait == IMPACT - 1 || wait == IMPACT, "the hit came " + wait + " ticks after the swing");
            q.client(() -> {
                QaContext.equal(ScytheDrops.INSTANCE.countFor(ravager.getId()), 3, "drops after the impact");
                float client = q.mc.player.getAttackStrengthScale(0.0F);
                QaContext.check(client > 0.2F, "the client's cooldown should count from the first click, is " + client);
            });
            QaContext.equal(time.sounds, 1, "swing sounds of one attack");
            QaContext.check(!time.soundAfterHit, "the swing sound should not wait for the hit");
            q.ticks(EquipmentTests.CHARGE);
            q.client(() -> q.mc.player.setXRot(-80.0F));
            q.ticks(2);
            q.input.attack();
            q.ticks(IMPACT + 4);
            QaContext.equal(time.sounds, 2, "swing sounds after a click at the air");
            q.note("hit " + wait + " ticks after the swing began");
        } finally {
            q.server(() -> {
                TickEvent.SERVER_POST.unregister(watcher);
            });
            q.client(() -> q.mc.getSoundManager().removeListener(listener));
            q.server(() -> EquipmentTests.discard(ravager));
        }
    }

    // ---- Attack speed ----

    /** Sets the player's attack speed with the scythe in hand; 0.5 is normal. */
    static void attackSpeed(QaContext q, double speed) {
        q.server(() -> Objects.requireNonNull(q.player().getAttribute(Attributes.ATTACK_SPEED)).setBaseValue(speed + 3.5));
        q.ticks(3);
    }

    /** The delay and the sound follow the attack speed; swings as fast as the cooldown allows all hit, once each. */
    private static void speeds(QaContext q) {
        speed(q, 0.25, 8);
        speed(q, 0.5, 8);
        speed(q, 0.75, 5);
        speed(q, 1.25, 3);
        speed(q, 5.0, 1);
        speed(q, 50.0, 1);
        attackSpeed(q, 0.5);
    }

    private static void speed(QaContext q, double speed, int impact) {
        attackSpeed(q, speed);
        LivingEntity ravager = q.server(() -> EquipmentTests.spawn(q, EntityType.RAVAGER, 0.5, 3.0));
        q.input.aim(ravager);
        q.ticks(2 * EquipmentTests.CHARGE);
        q.server(() -> QaContext.equal(ScytheCombat.impactTicks(q.player()), impact, "impact delay at speed " + speed));
        float pace = ScytheCombat.pace(impact);
        SoundEventListener[] listener = {null};
        for (int swing = 1; swing <= 2; swing++) {
            q.waitServer("a full charge", 100, () -> q.player().getAttackStrengthScale(0.5F) >= 1.0F && ravager.invulnerableTime == 0);
            Timeline time = new Timeline();
            float health = q.server(() -> ravager.getHealth());
            TickEvent.Server watcher = server -> watch(q, ravager, time, health);
            listener[0] = listener(time);
            q.client(() -> q.mc.getSoundManager().addListener(listener[0]));
            q.server(() -> {
                TickEvent.SERVER_PRE.register(watcher);
            });
            try {
                q.input.attack();
                q.ticks(impact + 2);
            } finally {
                q.server(() -> {
                    TickEvent.SERVER_PRE.unregister(watcher);
                });
                q.client(() -> q.mc.getSoundManager().removeListener(listener[0]));
            }
            String what = "swing " + swing + " at speed " + speed;
            QaContext.near(health - q.server(() -> ravager.getHealth()), 70.0, 0.01, "damage of " + what);
            // Before each tick: the click has been handled by the first look, the hit shows after its last tick.
            QaContext.equal(time.hit - time.swing, (long) impact, "ticks from click to hit of " + what);
            QaContext.equal(time.sounds, 1, "sounds of " + what);
            QaContext.near(time.pitch, Math.min(2.0F, pace), 0.04 * Math.min(2.0F, pace), "pitch of " + what);
            QaContext.check(!q.client(() -> ScytheAnimations.INSTANCE.isAttacking(q.mc.player)), what + " should have landed");
        }
        q.server(() -> EquipmentTests.discard(ravager));
        q.note("speed " + speed + ": hit after " + impact);
    }

    private static void watch(QaContext q, LivingEntity target, Timeline time, float health) {
        long now = q.level().getGameTime();
        if (time.swing < 0 && pending(q)) {
            time.swing = now;
        }
        if (time.hit < 0 && target.getHealth() < health) {
            time.hit = now;
        }
    }

    private static SoundEventListener listener(Timeline time) {
        //? if >=1.21 {
        return (sound, events, range) -> heard(sound, time);
        //?} else {
        /*return (sound, events) -> heard(sound, time);
        *///?}
    }

    private static void heard(SoundInstance sound, Timeline time) {
        if (EquipmentContent.SCYTHE_SWEEP_SOUND.getId().equals(soundId(sound))) {
            time.soundAfterHit |= time.sounds == 0 && time.hit >= 0;
            time.sounds++;
            time.pitch = sound.getPitch();
        }
    }

    private static Object soundId(SoundInstance sound) {
        //? if >=26.1 {
        return sound.getIdentifier();
        //?} else {
        /*return sound.getLocation();
        *///?}
    }

    /** Leaving the dimension during a swing ends it. */
    private static void otherDimension(QaContext q) {
        LivingEntity[] husk = {null};
        // The player falls while the End loads, which must not kill them on the way back.
        q.gameMode(GameType.CREATIVE);
        EquipmentTests.charged(q, () -> {
            husk[0] = husk(q);
            q.player().attack(husk[0]);
            QaContext.check(pending(q), "the swing should be under way");
        });
        q.cmd("execute in minecraft:the_end run tp @s 0.5 200 0.5");
        q.ticks(IMPACT + 4);
        q.server(() -> {
            QaContext.check(!pending(q), "changing dimension should end the swing");
            EquipmentTests.lost(husk[0], 0.0, "husk left behind in another dimension");
        });
        q.cmd("execute in minecraft:overworld run tp @s 0.5 " + Y + " 0.5");
        q.ticks(20);
        q.input.moveTo(0.5, Y, 0.5);
        q.gameMode(GameType.SURVIVAL);
        q.server(() -> QaContext.check(q.player().isAlive(), "the player should be back alive"));
    }
}
