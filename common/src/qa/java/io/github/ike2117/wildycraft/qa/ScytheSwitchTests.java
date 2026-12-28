package io.github.ike2117.wildycraft.qa;

import dev.architectury.event.events.client.ClientTickEvent;
import io.github.ike2117.wildycraft.client.equipment.ScytheSwitch;
import io.github.ike2117.wildycraft.mixin.LivingEntityAccessor;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;

/** Taking the scythe in hand, tick by tick on both sides. */
final class ScytheSwitchTests {
    private static final int SCYTHE = 0;
    private static final int AXE = 1;
    private static final int SWORD = 2;
    private static final int EMPTY = 5;

    private ScytheSwitchTests() {
    }

    /** One client tick after a hotbar key, with what the server had at about that time. */
    record Sample(float scale, double speed, int ticker, float height, float serverScale, float drop, boolean rising) {
        @Override
        public String toString() {
            return String.format(Locale.ROOT, "%.2f/%.1f/%d h%.2f d%.2f%s s%.2f", scale, speed, ticker, height, drop,
                    rising ? "+" : "", serverScale);
        }
    }

    static void switching(QaContext q) {
        equip(q);
        q.note("axe, as vanilla has it: " + record(q, EMPTY, AXE, 6));
        oneCooldown(q, EMPTY, "an empty hand");
        oneCooldown(q, AXE, "an axe");
        away(q);
        // The weak-hit bound measures cooldown alone. A random Apothic critical hit can exceed it.
        double originalCrit = EquipmentTests.apothicCritBase(q, 0.0);
        try {
            swings(q);
        } finally {
            EquipmentTests.apothicCritBase(q, originalCrit);
        }
        if (!q.spec.pictures()) {
            pictures(q, "2d", SCYTHE, 24);
            return;
        }
        pictures(q, "axe", AXE, 2, 14, 24, 40);
        pictures(q, "2d", SCYTHE, 2, 14, 24, 40);
        WeaponModelPackTests.toggle(q, true);
        try {
            pictures(q, "3d", SCYTHE, 1, 4, 7, 10, 13, 16, 19, 22, 25, 28, 31, 34, 37, 40, 43);
        } finally {
            WeaponModelPackTests.toggle(q, false);
        }
    }

    private static void equip(QaContext q) {
        PrayerTests.setup(q, 99, 99);
        q.gameMode(GameType.SURVIVAL);
        q.cmd("item replace entity @s hotbar.0 with " + EquipmentTests.SCYTHE,
                "item replace entity @s hotbar.1 with minecraft:iron_axe",
                "item replace entity @s hotbar.2 with minecraft:iron_sword");
    }

    /** The same with the 3D pack, for the test that has it on. */
    static void withModel(QaContext q) {
        q.resetView();
        equip(q);
        oneCooldown(q, SWORD, "a sword, with the 3D model");
    }

    /** The bar only ever fills, once, at the scythe's speed, and the scythe rises with it as vanilla's hand does. */
    private static void oneCooldown(QaContext q, int from, String what) {
        List<Sample> samples = record(q, from, SCYTHE, 48);
        QaContext.check(samples.size() >= 46, "too few samples: " + samples);
        int full = samples.size();
        for (int i = 0; i < samples.size(); i++) {
            Sample sample = samples.get(i);
            QaContext.near(sample.speed, 0.5, 0.001, "attack speed " + i + " ticks after " + what + " in " + samples);
            QaContext.check(sample.scale <= (i + 1) / 40.0F + 0.001F && (i == 0 || sample.scale >= samples.get(i - 1).scale),
                    "the cooldown after " + what + " should run once, at the scythe's speed: " + samples);
            full = sample.scale >= 1.0F ? Math.min(full, i) : full;
        }
        QaContext.check(full >= 39 && full <= 41, "the cooldown after " + what + " took " + full + " ticks");
        serverCooldown(samples, what);
        Sample middle = samples.get(20);
        QaContext.check(middle.rising && middle.drop > 0.8F && middle.height < 0.2F, "the scythe should be low halfway: " + middle);
        QaContext.check(samples.get(32).drop < middle.drop, "the scythe should rise: " + samples);
        Sample last = samples.get(samples.size() - 1);
        QaContext.check(!last.rising && last.drop == 0.0F, "the scythe should be up in the end: " + last);
        q.note("one cooldown of " + full + " ticks after " + what);
    }

    /** The server counts for itself: it is never ahead of what the player sees by more than the ticks between them. */
    private static void serverCooldown(List<Sample> samples, String what) {
        for (int i = 8; i < samples.size(); i++) {
            Sample sample = samples.get(i);
            QaContext.check(sample.serverScale <= sample.scale + 0.051F, "the server's cooldown after " + what
                    + " is ahead of the client's: " + samples);
        }
    }

    /** Leaving the scythe is as clean: the axe's own speed counts from the start. */
    private static void away(QaContext q) {
        List<Sample> samples = record(q, SCYTHE, AXE, 30);
        for (Sample sample : samples) {
            QaContext.near(sample.speed, 0.9, 0.001, "the axe's attack speed in " + samples);
            QaContext.check(!sample.rising, "only a scythe should be tracked");
        }
    }

    /** A swing brings a rising scythe up at once, stays weak, and never lowers the scythe itself. */
    private static void swings(QaContext q) {
        q.client(() -> q.mc.player.setXRot(-80.0F));
        record(q, EMPTY, SCYTHE, 12);
        List<Sample> early = swing(q);
        for (int i = 4; i < early.size(); i++) {
            QaContext.check(!early.get(i).rising && early.get(i).drop == 0.0F, "a swing should be in full view: " + early);
        }
        q.ticks(EquipmentTests.CHARGE);
        for (Sample sample : swing(q)) {
            QaContext.check(!sample.rising && sample.drop == 0.0F, "a swing should not lower the scythe: " + sample);
        }
        LivingEntity golem = q.server(() -> EquipmentTests.spawn(q, EntityType.IRON_GOLEM, 0.5, 2.5));
        q.input.aim(golem);
        record(q, EMPTY, SCYTHE, 5);
        q.input.attack();
        q.ticks(12);
        q.server(() -> {
            float dealt = EquipmentTests.HEALTH - golem.getHealth();
            QaContext.check(dealt > 0.0F && dealt < 12.0F, "a hit just after switching should be weak, dealt " + dealt);
            EquipmentTests.discard(golem);
        });
        q.client(() -> q.mc.player.setXRot(0.0F));
    }

    private static List<Sample> swing(QaContext q) {
        return record(q, 30, () -> KeyMapping.click(q.mc.options.keyAttack.getDefaultKey()));
    }

    /** The first-person view while the item comes up. */
    private static void pictures(QaContext q, String name, int slot, int... ticks) {
        press(q, EMPTY);
        q.ticks(12);
        q.client(() -> {
            q.mc.player.setYRot(0.0F);
            q.mc.player.setXRot(0.0F);
            QaCompat.clearToasts(q.mc);
        });
        press(q, slot);
        long start = q.runtime.ticks();
        for (int tick : ticks) {
            int delay = (int) (start + tick - q.runtime.ticks());
            if (delay > 0) {
                q.ticks(delay);
            }
            q.captureFrame("scythe-rise-" + name + "-" + tick + ".png", 1);
        }
    }

    private static void press(QaContext q, int slot) {
        q.client(() -> KeyMapping.click(q.mc.options.keyHotbarSlots[slot].getDefaultKey()));
    }

    /** Settles on one slot, presses the key of another, and records every client tick from then on. */
    static List<Sample> record(QaContext q, int from, int to, int ticks) {
        press(q, from);
        q.ticks(EquipmentTests.CHARGE);
        return record(q, ticks, () -> KeyMapping.click(q.mc.options.keyHotbarSlots[to].getDefaultKey()));
    }

    private static List<Sample> record(QaContext q, int ticks, Runnable action) {
        List<Sample> samples = new ArrayList<>();
        ClientTickEvent.Client recorder = mc -> samples.add(sample(q, mc));
        q.client(() -> {
            ClientTickEvent.CLIENT_POST.register(recorder);
            action.run();
        });
        q.ticks(ticks);
        q.client(() -> {
            ClientTickEvent.CLIENT_POST.unregister(recorder);
        });
        // The key counts from the next tick on; registering may already have caught the end of this one.
        return q.client(() -> List.copyOf(samples.get(0).ticker > 1 ? samples.subList(1, samples.size()) : samples));
    }

    private static Sample sample(QaContext q, Minecraft mc) {
        LocalPlayer client = mc.player;
        float vanilla = 1.0F - height(mc);
        return new Sample(client.getAttackStrengthScale(0.0F), client.getAttributeValue(Attributes.ATTACK_SPEED), ticker(client),
                1.0F - vanilla, q.player().getAttackStrengthScale(0.0F), ScytheSwitch.INSTANCE.drop(client, vanilla, 0.0F),
                (boolean) field(ScytheSwitch.INSTANCE, "rising"));
    }

    private static int ticker(Player player) {
        return ((LivingEntityAccessor) player).wildycraft$getAttackCharge();
    }

    private static float height(Minecraft mc) {
        return (float) field(mc.gameRenderer.itemInHandRenderer, "mainHandHeight");
    }

    private static Object field(Object owner, String name) {
        try {
            return QaReflect.get(owner, name);
        } catch (ReflectiveOperationException e) {
            throw new QaContext.QaFailure("no field " + name + ": " + e);
        }
    }
}
