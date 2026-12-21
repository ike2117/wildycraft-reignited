package io.github.ike2117.wildycraft.client.prayer;

import io.github.ike2117.wildycraft.prayer.net.PrayerAltarAnimationPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
//? if >=26.1 {
import org.jspecify.annotations.Nullable;
//?} else {
/*import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;
*///?}

/** Client-thread gestures keyed by player identity, scoped to the current level. */
public final class AltarAnimations {
    public static final AltarAnimations INSTANCE = new AltarAnimations();
    private static final DustParticleOptions BLUE_DEEP = dust(0x1E6BFF, 0.62F);
    private static final DustParticleOptions BLUE_CORE = dust(0x5CE1FF, 0.70F);
    private static final DustParticleOptions BLUE_WHITE = dust(0xD6F8FF, 0.55F);
    private static final DustParticleOptions BLUE_FADE = dust(0x4CC9F0, 0.38F);
    private static final DustParticleOptions VIOLET = dust(0xB479FF, 0.65F);
    private final Gesture[] slots = new Gesture[128];
    private @Nullable ClientLevel level;
    private long sequence;
    private int active;

    private AltarAnimations() {
        for (int i = 0; i < slots.length; i++) {
            slots[i] = new Gesture();
        }
    }

    private static DustParticleOptions dust(int rgb, float scale) {
        //? if >=26.1 {
        return new DustParticleOptions(rgb, scale);
        //?} else {
        /*return new DustParticleOptions(new Vector3f((rgb >> 16 & 0xFF) / 255.0F, (rgb >> 8 & 0xFF) / 255.0F,
                (rgb & 0xFF) / 255.0F), scale);
        *///?}
    }

    private void changeLevel(@Nullable ClientLevel current) {
        if (level != current) {
            for (Gesture slot : slots) {
                slot.player = null;
            }
            level = current;
            sequence = 0;
            active = 0;
        }
    }

    void start(PrayerAltarAnimationPayload payload) {
        ClientLevel current = Minecraft.getInstance().level;
        changeLevel(current);
        if (current == null || !(current.getEntity(payload.entityId()) instanceof Player player)) {
            return;
        }
        Gesture candidate = slots[0];
        for (Gesture slot : slots) {
            if (slot.player == player) {
                candidate = slot;
                break;
            }
            if (candidate.player != null && (slot.player == null || slot.order < candidate.order)) {
                candidate = slot;
            }
        }
        if (candidate.player == null) {
            active++;
        }
        candidate.start(player, payload, ++sequence);
    }

    public void tick(Minecraft mc) {
        ClientLevel current = mc.level;
        changeLevel(current);
        if (current == null || active == 0 || mc.isPaused()) {
            return;
        }
        for (Gesture slot : slots) {
            Player player = slot.player;
            if (player != null && (player.isRemoved() || !slot.advance(current, player))) {
                active--;
                slot.player = null;
            }
        }
    }

    public void sample(Entity actor, float partial, AltarPose pose) {
        if (active == 0) {
            pose.set(false, 0, 0);
            return;
        }
        for (Gesture slot : slots) {
            if (slot.player == actor) {
                slot.sample(partial, pose);
                return;
            }
        }
        pose.set(false, 0, 0);
    }

    private static final class Gesture {
        private @Nullable Player player;
        private long order;
        private int age;
        private int cancelled;
        private boolean offering;
        private boolean saved;
        private double startX;
        private double startZ;
        private double x;
        private double y;
        private double z;

        private void start(Player actor, PrayerAltarAnimationPayload payload, long serial) {
            player = actor;
            order = serial;
            age = 0;
            cancelled = -1;
            offering = payload.offering();
            saved = payload.saved();
            startX = actor.getX();
            startZ = actor.getZ();
            x = payload.altar().getX() + 0.5;
            y = payload.altar().getY();
            z = payload.altar().getZ() + 0.5;
        }

        private boolean advance(ClientLevel world, Player actor) {
            double dx = actor.getX() - startX;
            double dz = actor.getZ() - startZ;
            if (cancelled < 0 && (dx * dx + dz * dz > 0.15 * 0.15 || !actor.onGround() || actor.swinging
                    || actor.isUsingItem() || actor.isSwimming() || actor.isPassenger() || actor.getPose() != Pose.STANDING)) {
                cancelled = age + 1;
            }
            age++;
            if (cancelled >= 0) {
                return age < cancelled + 2;
            }
            if (offering) {
                offer(world);
            } else if (age >= 8 && age <= 28 && age % 3 == 2) {
                double t = (age - 8) / 20.0;
                double radius = 0.44 * (1 - t);
                double dxArc = Math.cos(t * Math.PI * 2) * radius;
                double dzArc = Math.sin(t * Math.PI * 2) * radius;
                world.addParticle(ParticleTypes.END_ROD, x + dxArc, y + 0.9 + t * 0.7, z + dzArc, 0, 0.015, 0);
                world.addParticle(ParticleTypes.END_ROD, x - dxArc, y + 0.9 + t * 0.7, z - dzArc, 0, 0.015, 0);
            }
            if (!offering && age == 28) {
                for (int i = 0; i < 6; i++) {
                    double angle = i * Math.PI / 3;
                    world.addParticle(ParticleTypes.END_ROD,
                            x, y + 1.6, z, Math.cos(angle) * 0.075, 0.025, Math.sin(angle) * 0.075);
                }
            }
            return age < (offering ? AltarPose.OFFER_TICKS : AltarPose.RESTORE_TICKS);
        }

        private void offer(ClientLevel world) {
            if (age < 4 || age > 26) {
                return;
            }
            double expand = AltarPose.smooth((age - 4) / 6F);
            double rise = AltarPose.smooth((age - 20) / 6F);
            double radius = 0.14 + expand * (0.32 + 0.015 * Math.sin(age * 0.6));
            double height = y + 1.18 + rise * 0.28;
            double spin = age * 0.42;
            for (int arm = 0; arm < 3; arm++) {
                double baseAngle = spin + arm * (Math.PI * 2.0 / 3.0);
                spawnArc(world, baseAngle, radius, height, rise > 0);
            }
            if (age >= 10 && age <= 20 && age % 4 == 0) {
                double dx = Math.cos(spin) * 0.16;
                double dz = Math.sin(spin) * 0.16;
                world.addParticle(ParticleTypes.SOUL_FIRE_FLAME, x + dx, height, z + dz, 0, 0.02, 0);
                if (saved) {
                    world.addParticle(ParticleTypes.SOUL, x - dx, height, z - dz, 0, 0.075, 0);
                }
            }
        }

        private void spawnArc(ClientLevel world, double baseAngle, double radius, double height, boolean fading) {
            for (int step = 0; step < 5; step++) {
                double angle = baseAngle - step * 0.28;
                double r = radius * (1.0 - step * 0.05);
                DustParticleOptions dust = arcColor(step, fading);
                world.addParticle(dust, x + Math.cos(angle) * r, height, z + Math.sin(angle) * r, 0, 0, 0);
            }
        }

        private DustParticleOptions arcColor(int step, boolean fading) {
            if (fading) {
                return BLUE_FADE;
            }
            if (step == 0) {
                return saved ? VIOLET : BLUE_WHITE;
            }
            return step <= 2 ? BLUE_CORE : BLUE_DEEP;
        }

        private void sample(float partial, AltarPose pose) {
            float time = Math.max(0, age + partial);
            float fade = cancelled < 0 ? 1 : 1 - AltarPose.smooth((time - cancelled) / 2);
            pose.set(offering, cancelled < 0 ? time : Math.min(time, cancelled), fade);
        }
    }
}
