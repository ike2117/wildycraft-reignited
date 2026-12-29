package io.github.ike2117.wildycraft.qa;

import com.mojang.authlib.GameProfile;
import dev.architectury.event.EventResult;
import dev.architectury.event.events.common.EntityEvent;
import io.github.ike2117.wildycraft.client.equipment.ScytheAnimations;
import io.github.ike2117.wildycraft.client.equipment.ScytheSlashRenderer;
import io.github.ike2117.wildycraft.client.equipment.ScytheSwingPose;
import io.github.ike2117.wildycraft.equipment.ScytheCombat;
import io.github.ike2117.wildycraft.equipment.ScytheSettings;
import io.github.ike2117.wildycraft.equipment.ScytheSwinger;
import io.github.ike2117.wildycraft.equipment.net.ScytheSwingPayload;
import java.io.IOException;
import java.lang.reflect.Array;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.client.CameraType;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.player.LocalPlayer;
//? if >=26.1 {
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
//?} else {
/*import net.minecraft.client.renderer.entity.player.PlayerRenderer;
*///?}
//? if >=1.21 {
import net.minecraft.server.level.ClientInformation;
//?}
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.TamableAnimal;
//? if >=26.1 {
import net.minecraft.world.entity.animal.equine.AbstractHorse;
//?} else {
/*import net.minecraft.world.entity.animal.horse.AbstractHorse;
*///?}
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
//? if >=26.1 {
import net.minecraft.world.level.gamerules.GameRules;
//?}
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.scores.PlayerTeam;

/** Whom the scythe's extra hits spare, what cuts a swing short, and when its animation runs. */
final class ScytheRuleTests {
    private static final double Y = EquipmentTests.Y;
    private static final GameProfile PROFILE =
            new GameProfile(UUID.fromString("5c7ade00-0000-4000-8000-000000000001"), "QaStranger");

    private ScytheRuleTests() {
    }

    static void rules(QaContext q) {
        PrayerTests.setup(q, 99, 99);
        q.gameMode(GameType.SURVIVAL);
        Difficulty originalDifficulty = q.server(() -> q.level().getDifficulty());
        EquipmentTests.difficulty(q, Difficulty.NORMAL);
        double originalCrit = EquipmentTests.apothicCritBase(q, 0.0);
        try {
            q.input.hold(EquipmentTests.SCYTHE);
            wholeArc(q);
            pets(q);
            vehicle(q);
            interrupted(q);
            dragonSharpness(q);
            motion(q);
            cutShort(q);
            swingAgain(q);
            misses(q);
            armPose(q);
            q.server(() -> QaContext.expectLog("scythe-damage", () -> settingsFile(q)));
            q.note("the damage file: 1 to 2048 counts, anything else gives the default");
        } finally {
            q.resetView();
            q.cmd("item replace entity @s weapon.offhand with minecraft:air");
            EquipmentTests.apothicCritBase(q, originalCrit);
            q.discardMobs();
            EquipmentTests.difficulty(q, originalDifficulty);
        }
    }

    /** The scythe's damage file: a whole number in range counts, anything else means the default. */
    private static void settingsFile(QaContext q) throws IOException {
        QaContext.near(ScytheSettings.read(ScytheSettings.file()), 40.0, 0.0, "damage in the file the tests run with");
        Path file = Files.createTempFile("scythe", ".json");
        try {
            reads(file, "{\"attackDamage\": 55}", 55);
            reads(file, "{}", ScytheSettings.DEFAULT_ATTACK_DAMAGE);
            reads(file, "{\"attackDamage\": 0}", ScytheSettings.DEFAULT_ATTACK_DAMAGE);
            reads(file, "{\"attackDamage\": 2049}", ScytheSettings.DEFAULT_ATTACK_DAMAGE);
            reads(file, "{\"attackDamage\": 1.5}", ScytheSettings.DEFAULT_ATTACK_DAMAGE);
            reads(file, "{\"attackDamage\": \"55\"}", ScytheSettings.DEFAULT_ATTACK_DAMAGE);
            reads(file, "{broken", ScytheSettings.DEFAULT_ATTACK_DAMAGE);
            List<String> saveProblems = new ArrayList<>();
            QaContext.check(!ScytheSettings.save(file, 120, saveProblems::add), "saving over a corrupt scythe file should fail");
            QaContext.equal(saveProblems.size(), 1, "corrupt scythe save problems: " + saveProblems);
            QaContext.equal(Files.readString(file), "{broken", "corrupt scythe file must not be overwritten");
            Files.deleteIfExists(file);
            saveProblems.clear();
            QaContext.check(ScytheSettings.save(file, 120, saveProblems::add), "saving a valid scythe damage should succeed");
            QaContext.equal(saveProblems.size(), 0, "no save problems expected: " + saveProblems);
            QaContext.near(ScytheSettings.read(file), 120.0, 0.0, "damage read back after save");
            QaContext.check(!ScytheSettings.save(file, 0, saveProblems::add), "saving 0 scythe damage should fail");
            QaContext.check(!ScytheSettings.save(file, 2049, saveProblems::add), "saving 2049 scythe damage should fail");
            QaContext.equal(saveProblems.size(), 2, "out-of-range scythe save problems: " + saveProblems);
            QaContext.near(ScytheSettings.read(file), 120.0, 0.0, "damage unchanged after rejected saves");
        } finally {
            Files.deleteIfExists(file);
        }
    }

    private static void reads(Path file, String text, int damage) throws IOException {
        Files.writeString(file, text);
        QaContext.near(ScytheSettings.read(file), damage, 0.0, "damage read from " + text);
    }

    private static LivingEntity husk(QaContext q, double x, double z) {
        return EquipmentTests.spawn(q, EntityType.HUSK, x, z);
    }

    /** A target at one end of the arc leaves hits for one at the other end. */
    private static void wholeArc(QaContext q) {
        EquipmentTests.charged(q, () -> {
            LivingEntity left = husk(q, 2.0, 2.2);
            LivingEntity right = husk(q, -1.0, 2.2);
            EquipmentTests.hit(q, left);
            EquipmentTests.lost(left, 40.0, "husk at the left end of the arc");
            EquipmentTests.lost(right, 20.0, "husk at the right end of the arc");
            EquipmentTests.discard(left, right);
        });
    }

    // ---- Pets ----

    /** Another player's wolf and horse are fair game only if their owner is. */
    private static void pets(QaContext q) {
        //? if >=26.1 {
        boolean original = q.server(() -> q.level().isPvpAllowed());
        //?} else {
        /*boolean original = q.server(() -> q.level().getServer().isPvpAllowed());
        *///?}
        try {
            pvp(q, false);
            petSwing(q, "PvP off", false, stranger -> { });
            pvp(q, true);
            petSwing(q, "PvP on", true, stranger -> { });
            petSwing(q, "an absent owner", false, stranger -> {
                stranger.setRemoved(Entity.RemovalReason.UNLOADED_WITH_PLAYER);
                q.level().players().remove(stranger);
            });
            petSwing(q, "a creative owner", false, stranger -> stranger.creative = true);
            petSwing(q, "an owner on the same team", false, stranger -> {
                PlayerTeam team = q.level().getScoreboard().addPlayerTeam("qa_scythe");
                q.level().getScoreboard().addPlayerToTeam(q.player().getScoreboardName(), team);
                q.level().getScoreboard().addPlayerToTeam(stranger.getScoreboardName(), team);
            });
        } finally {
            pvp(q, original);
        }
    }

    private static void pvp(QaContext q, boolean allowed) {
        //? if >=26.1 {
        q.server(() -> q.level().getGameRules().set(GameRules.PVP, allowed, q.level().getServer()));
        //?} else {
        /*q.server(() -> q.level().getServer().setPvpAllowed(allowed));
        *///?}
    }

    private static void petSwing(QaContext q, String what, boolean hit, Consumer<Stranger> arrange) {
        EquipmentTests.charged(q, () -> {
            Stranger stranger = new Stranger(q);
            q.level().players().add(stranger);
            try {
                arrange.accept(stranger);
                LivingEntity first = husk(q, 0.5, 2.5);
                LivingEntity wolf = pet(q, EntityType.WOLF, 0.1, stranger);
                LivingEntity horse = pet(q, EntityType.HORSE, 1.0, stranger);
                LivingEntity last = husk(q, -0.9, 2.5);
                EquipmentTests.hit(q, first);
                EquipmentTests.lost(first, 40.0, "husk among pets with " + what);
                EquipmentTests.lost(wolf, hit ? 20.0 : 0.0, "another player's wolf with " + what);
                EquipmentTests.lost(horse, hit ? 10.0 : 0.0, "another player's horse with " + what);
                EquipmentTests.lost(last, hit ? 0.0 : 20.0, "husk past the pets with " + what);
                EquipmentTests.discard(first, wolf, horse, last);
            } finally {
                q.level().players().remove(stranger);
                PlayerTeam team = q.level().getScoreboard().getPlayerTeam("qa_scythe");
                if (team != null) {
                    q.level().getScoreboard().removePlayerTeam(team);
                }
            }
        });
    }

    /** A second player, too far off to be sent anything: it has no connection. Only the level's player list knows it. */
    static final class Stranger extends ServerPlayer {
        /** The real one would be the world's default game mode, and changing it takes a connection. */
        private boolean creative;

        Stranger(QaContext q) {
            //? if >=1.21 {
            super(q.level().getServer(), q.level(), PROFILE, ClientInformation.createDefault());
            //?} else {
            /*super(q.level().getServer(), q.level(), PROFILE);
            *///?}
            setPos(5000.0, Y, 5000.0);
        }

        @Override
        public boolean isCreative() {
            return creative;
        }
    }

    private static LivingEntity pet(QaContext q, EntityType<? extends LivingEntity> type, double x, Player owner) {
        LivingEntity pet = EquipmentTests.spawn(q, type, x, 2.5);
        //? if >=26.1 {
        if (pet instanceof AbstractHorse horse) {
            horse.setOwner(owner);
        } else if (pet instanceof TamableAnimal tamable) {
            tamable.setOwner(owner);
        }
        //?} else {
        /*if (pet instanceof AbstractHorse horse) {
            horse.setOwnerUUID(owner.getUUID());
        } else if (pet instanceof TamableAnimal tamable) {
            tamable.setOwnerUUID(owner.getUUID());
        }
        *///?}
        return pet;
    }

    // ---- What ends or limits a swing ----

    /** Neither the player's mount nor another passenger of it is hit. */
    private static void vehicle(QaContext q) {
        EquipmentTests.charged(q, () -> {
            LivingEntity first = husk(q, 0.5, 2.5);
            LivingEntity mount = EquipmentTests.spawn(q, EntityType.PIG, 0.5, 1.5);
            LivingEntity passenger = husk(q, 1.0, 2.5);
            LivingEntity last = husk(q, -0.9, 2.5);
            //? if >=26.1 {
            boolean riding = passenger.startRiding(mount, true, true) && q.player().startRiding(mount, true, true);
            //?} else {
            /*boolean riding = passenger.startRiding(mount, true) && q.player().startRiding(mount, true);
            *///?}
            try {
                QaContext.check(riding, "both should ride the pig");
                passenger.setPos(1.0, Y, 2.5);
                q.player().setPos(0.5, Y, 0.5);
                EquipmentTests.hit(q, first);
                EquipmentTests.lost(first, 40.0, "husk attacked from a mount");
                EquipmentTests.lost(mount, 0.0, "the player's mount");
                EquipmentTests.lost(passenger, 0.0, "a passenger of the same mount");
                EquipmentTests.lost(last, 20.0, "husk past the mount");
            } finally {
                q.player().stopRiding();
                EquipmentTests.discard(first, mount, passenger, last);
            }
        });
        q.input.moveTo(0.5, Y, 0.5);
    }

    /** Losing the scythe to one hit's side effects ends the swing; losing a target passes its hit on. */
    private static void interrupted(QaContext q) {
        EquipmentTests.charged(q, () -> {
            LivingEntity first = husk(q, 0.5, 2.5);
            LivingEntity near = husk(q, 1.3, 2.5);
            LivingEntity next = husk(q, -0.5, 2.5);
            ItemStack scythe = q.player().getMainHandItem();
            whenHurt(near, 1, () -> q.player().setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY),
                    () -> EquipmentTests.hit(q, first));
            q.player().setItemSlot(EquipmentSlot.MAINHAND, scythe);
            EquipmentTests.lost(first, 40.0, "first husk of a disarmed swing");
            EquipmentTests.lost(near, 20.0, "husk whose hit disarms the player");
            EquipmentTests.lost(next, 0.0, "husk after the player was disarmed");
            EquipmentTests.discard(first, near, next);
        });
        EquipmentTests.charged(q, () -> {
            LivingEntity ravager = EquipmentTests.spawn(q, EntityType.RAVAGER, 0.5, 2.5);
            ItemStack scythe = q.player().getMainHandItem();
            whenHurt(ravager, 2, () -> q.player().setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY),
                    () -> EquipmentTests.hit(q, ravager));
            q.player().setItemSlot(EquipmentSlot.MAINHAND, scythe);
            EquipmentTests.lost(ravager, 60.0, "ravager whose second hit disarms the player");
            EquipmentTests.discard(ravager);
        });
        EquipmentTests.charged(q, () -> {
            LivingEntity first = husk(q, 0.5, 2.5);
            LivingEntity near = husk(q, 1.0, 2.5);
            LivingEntity doomed = husk(q, -0.2, 2.5);
            LivingEntity last = husk(q, -0.9, 2.5);
            whenHurt(near, 1, () -> doomed.setHealth(0.0F), () -> EquipmentTests.hit(q, first));
            EquipmentTests.lost(near, 20.0, "husk whose hit kills its neighbour");
            EquipmentTests.lost(last, 10.0, "husk past one that died during the swing");
            EquipmentTests.discard(first, near, doomed, last);
        });
    }

    /** Runs the reaction while {@code victim} takes its {@code count}th hit of the action. */
    private static void whenHurt(LivingEntity victim, int count, Runnable reaction, Runnable action) {
        int[] hits = {0};
        EntityEvent.LivingHurt listener = (entity, source, amount) -> {
            if (entity == victim && ++hits[0] == count) {
                reaction.run();
            }
            return EventResult.pass();
        };
        EntityEvent.LIVING_HURT.register(listener);
        try {
            action.run();
        } finally {
            EntityEvent.LIVING_HURT.unregister(listener);
        }
        QaContext.check(hits[0] >= count, victim + " was hit " + hits[0] + " times, expected " + count);
    }

    /** Sharpness V helps all three hits on a dragon part, as it does the first one. */
    private static void dragonSharpness(QaContext q) {
        EquipmentTests.charged(q, () -> {
            ItemStack plain = q.player().getMainHandItem();
            ItemStack sharp = plain.copy();
            //? if >=1.21 {
            sharp.enchant(PrayerItemTests.enchantment(q, Enchantments.SHARPNESS), 5);
            //?} else {
            /*sharp.enchant(Enchantments.SHARPNESS, 5);
            *///?}
            q.player().setItemSlot(EquipmentSlot.MAINHAND, sharp);
            EnderDragon dragon = EquipmentTests.createDragon(q);
            EquipmentTests.hit(q, dragon.head);
            q.player().setItemSlot(EquipmentSlot.MAINHAND, plain);
            QaContext.near(200.0F - dragon.getHealth(), 43.0 * 1.75, 0.01, "Sharpness V damage to a dragon's head");
        });
    }

    // ---- Client ----

    /** An attack swings at once; the body drops the pose when vanilla needs it, and the motion ends with the weapon. */
    private static void motion(QaContext q) {
        q.input.moveTo(0.5, Y, 0.5);
        // Attack events on Forge and NeoForge report the hand that last used an item, which must not matter.
        q.client(() -> {
            q.mc.player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.SHIELD));
            q.mc.player.startUsingItem(InteractionHand.OFF_HAND);
            q.mc.player.stopUsingItem();
            q.mc.player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
            QaContext.equal(q.mc.player.getUsedItemHand(), InteractionHand.OFF_HAND, "hand that last used an item");
        });
        q.cmd("item replace entity @s hotbar.1 with " + EquipmentTests.SCYTHE);
        LivingEntity ravager = q.server(() -> EquipmentTests.spawn(q, EntityType.RAVAGER, 0.5, 3.0));
        q.input.aim(ravager);
        q.ticks(EquipmentTests.CHARGE);
        q.client(() -> {
            LocalPlayer player = q.mc.player;
            QaContext.check(!swinging(player), "no swing should run yet");
            q.mc.gameMode.attack(player, q.mc.level.getEntity(ravager.getId()));
            QaContext.check(swinging(player), "an attack should swing before the server answers");
            // A client player with a bed is moved to it.
            Vec3 position = player.position();
            poseless(player, "sleeping", () -> player.setSleepingPos(player.blockPosition()), player::clearSleepingPos);
            player.setPos(position);
            poseless(player, "gliding", player::startFallFlying, player::stopFallFlying);
            poseless(player, "swimming", () -> player.setPose(Pose.SWIMMING), () -> player.setPose(Pose.STANDING));
            float health = player.getHealth();
            poseless(player, "dead", () -> player.setHealth(0.0F), () -> player.setHealth(health));
            QaContext.check(swinging(player), "the swing should still run");
            select(player, 1);
            QaContext.check(!swinging(player), "a scythe in another slot should not take over the swing");
        });
        q.ticks(1);
        q.client(() -> {
            select(q.mc.player, 0);
            QaContext.check(!swinging(q.mc.player), "switching back should not resume the swing");
        });
        q.input.settle();
        q.discardMobs();
        q.cmd("item replace entity @s hotbar.1 with minecraft:air");
    }

    /** A swing cut short just before its impact is silenced; hits that have landed are shown whatever is held by then. */
    private static void cutShort(QaContext q) {
        q.ticks(EquipmentTests.CHARGE);
        q.client(() -> {
            LocalPlayer player = q.mc.player;
            QaReflect.call(ScytheAnimations.INSTANCE, "predict", player, false);
            Object slot = slot(player);
            QaContext.check(slot != null, "a click should begin a motion");
            Object sound = QaReflect.get(slot, "sound");
            for (int i = 1; i < ScytheCombat.IMPACT_TICKS; i++) {
                ScytheAnimations.INSTANCE.tick(q.mc);
            }
            QaContext.check(sound != null && QaReflect.get(slot, "sound") == sound, "the swing should still be heard");
            select(player, 1);
            try {
                ScytheAnimations.INSTANCE.tick(q.mc);
                QaContext.check(slot(player) == null, "switching away should end the motion");
                // SwingSlot#end stops the sound of a motion that has not reached this age.
                QaContext.equal(QaReflect.get(slot, "age"), ScytheCombat.IMPACT_TICKS - 1, "age of the motion that was cut short");
                QaContext.equal(slashes(), 0, "slashes before the hits");
                QaReflect.call(ScytheAnimations.INSTANCE, "onServerSwing", new ScytheSwingPayload(player.getId(), 0.0F, 0.0F,
                        (byte) 2, (byte) ScytheCombat.IMPACT_TICKS));
                QaContext.equal(slashes(), 1, "slashes of hits that landed before the switch");
                QaContext.check(slot(player) == null, "late hits should not begin a motion without the scythe");
            } finally {
                select(player, 0);
            }
        });
        q.ticks(20);
    }

    /** A new swing during the follow-through of the last one starts from where the scythe is, not from its rest. */
    private static void swingAgain(QaContext q) {
        q.ticks(EquipmentTests.CHARGE);
        q.client(() -> {
            LocalPlayer player = q.mc.player;
            QaReflect.call(ScytheAnimations.INSTANCE, "predict", player, false);
            for (int i = 0; i < ScytheCombat.IMPACT_TICKS + 3; i++) {
                ScytheAnimations.INSTANCE.tick(q.mc);
            }
            float before = heading(player);
            QaReflect.call(ScytheAnimations.INSTANCE, "predict", player, false);
            QaContext.equal(QaReflect.get(slot(player), "age"), 0, "age of the second swing");
            QaContext.check(Math.abs(heading(player) - before) < 0.01F,
                    "the scythe jumped from " + before + " to " + heading(player) + " as the second swing began");
        });
        q.ticks(EquipmentTests.CHARGE);
    }

    private static float heading(LocalPlayer player) throws ReflectiveOperationException {
        ScytheSwingPose pose = new ScytheSwingPose();
        ScytheAnimations.INSTANCE.sample(player, 0.0F, pose);
        return (float) QaReflect.get(pose, "yaw");
    }

    private static Object slot(LocalPlayer player) throws ReflectiveOperationException {
        Object slots = QaReflect.get(ScytheAnimations.INSTANCE, "slots");
        for (int i = 0; i < Array.getLength(slots); i++) {
            if (QaReflect.get(Array.get(slots, i), "player") == player) {
                return Array.get(slots, i);
            }
        }
        return null;
    }

    private static int slashes() throws ReflectiveOperationException {
        Object arcs = QaReflect.get(ScytheSlashRenderer.INSTANCE, "arcs");
        int active = 0;
        for (int i = 0; i < Array.getLength(arcs); i++) {
            active += (int) QaReflect.get(Array.get(arcs, i), "hits") > 0 ? 1 : 0;
        }
        return active;
    }

    private static void poseless(LocalPlayer player, String state, Runnable enter, Runnable leave) {
        enter.run();
        boolean posed = swinging(player);
        leave.run();
        QaContext.check(!posed, "a player who is " + state + " should not have the scythe's pose");
        QaContext.check(swinging(player), "the pose should come back after " + state);
    }

    /** Only a swing in progress reaches for the pole with the other hand. */
    private static boolean swinging(LocalPlayer player) {
        ScytheSwingPose pose = new ScytheSwingPose();
        ScytheAnimations.INSTANCE.sample(player, 1.0F, pose);
        return pose.reaching();
    }

    static void select(LocalPlayer player, int slot) {
        //? if >=26.1 {
        player.getInventory().setSelectedSlot(slot);
        //?} else {
        /*player.getInventory().selected = slot;
        *///?}
    }

    /** A click at the air reaches the server, which shows it only with a scythe in hand and not too often. */
    private static void misses(QaContext q) {
        q.client(() -> q.mc.player.setXRot(-80.0F));
        q.ticks(EquipmentTests.CHARGE);
        long before = q.server(() -> lastSwing(q));
        q.input.attack();
        q.waitServer("the server to show a miss", 20, () -> lastSwing(q) > before);
        long shown = q.server(() -> lastSwing(q));
        q.server(() -> {
            ((ScytheSwinger) q.player()).wildycraft$setLastSwing(q.level().getGameTime() - 3);
            ScytheCombat.miss(q.player());
            QaContext.equal(lastSwing(q), q.level().getGameTime() - 3, "last swing shown after one too soon");
            ((ScytheSwinger) q.player()).wildycraft$setLastSwing(q.level().getGameTime() - 4);
            ScytheCombat.miss(q.player());
            QaContext.equal(lastSwing(q), q.level().getGameTime(), "last swing shown after a pause");
            ((ScytheSwinger) q.player()).wildycraft$setLastSwing(shown);
        });
        q.input.hold("minecraft:iron_sword");
        q.server(() -> {
            ScytheCombat.miss(q.player());
            QaContext.equal(lastSwing(q), shown, "last swing shown after a miss with a sword");
        });
    }

    private static long lastSwing(QaContext q) {
        return ((ScytheSwinger) q.player()).wildycraft$getLastSwing();
    }

    /** A loaded crossbow in the off hand poses the arm next to a sword but not next to a scythe. */
    private static void armPose(QaContext q) {
        EquipmentTests.offHand(q, EquipmentTests.CROSSBOW);
        q.view(CameraType.THIRD_PERSON_FRONT, true);
        for (String item : List.of("minecraft:iron_sword", EquipmentTests.SCYTHE)) {
            q.input.hold(item);
            q.ticks(5);
            HumanoidModel.ArmPose wanted = item.equals("minecraft:iron_sword") ? HumanoidModel.ArmPose.CROSSBOW_HOLD
                    : HumanoidModel.ArmPose.EMPTY;
            QaContext.equal(q.client(() -> offArmPose(q)), wanted, "off arm pose next to " + item);
        }
    }

    private static HumanoidModel.ArmPose offArmPose(QaContext q) {
        //? if >=26.1 {
        if (q.mc.getEntityRenderDispatcher().extractEntity(q.mc.player, 1.0F) instanceof AvatarRenderState state) {
            return state.leftArmPose;
        }
        //?} else {
        /*// Set by the last frame, which drew the player in third person.
        if (q.mc.getEntityRenderDispatcher().getRenderer(q.mc.player) instanceof PlayerRenderer renderer) {
            return renderer.getModel().leftArmPose;
        }
        *///?}
        throw new QaContext.QaFailure("the player has no player renderer");
    }
}
