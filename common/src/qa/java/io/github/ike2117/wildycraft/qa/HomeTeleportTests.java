package io.github.ike2117.wildycraft.qa;

import io.github.ike2117.wildycraft.client.teleport.HomeTeleportClient;
import io.github.ike2117.wildycraft.compat.ServerCompat;
import io.github.ike2117.wildycraft.world.GielinorWorld;
import io.github.ike2117.wildycraft.world.carver.ArrivalArea;
import io.github.ike2117.wildycraft.world.teleport.HomeTeleportContent;
import io.github.ike2117.wildycraft.world.teleport.HomeTeleportData;
import io.github.ike2117.wildycraft.world.teleport.HomeTeleportData.SavedReturn;
import io.github.ike2117.wildycraft.world.teleport.HomeTeleportPhase;
import io.github.ike2117.wildycraft.world.teleport.HomeTeleportService;
import io.github.ike2117.wildycraft.world.teleport.HomeTeleportSettings;
import java.io.IOException;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;

/** The Chronicle: there and back again, what stops it, where it takes a player whose way back is gone, and how it looks. */
final class HomeTeleportTests {
    private static final String BOOK = "wildycraft:chronicle";
    private static final String OVERWORLD = "minecraft:overworld";
    private static final double X = 2.25;
    private static final double Y = QaSuite.FLOOR + 1;
    private static final double Z = 3.75;
    private static final float YAW = 37;
    private static final float PITCH = 12;
    /** Loading Gielinor takes real time, in which many ticks pass. */
    private static final int PATIENCE = 6000;
    private static final int[] CAST_PICTURES = {4, 24, 45, 65, 85, 105, 122, 140, 158, 172, 190, 215, 235, 246, 252};
    private static final int[] ARRIVAL_PICTURES = {4, 14, 26, 38, 50, 62, 74, 90};
    private static final int[] GEAR_PICTURES = {45, 105, 172};

    private final QaContext q;

    private HomeTeleportTests(QaContext q) {
        this.q = q;
    }

    // ---- There and back ----

    static void roundTrip(QaContext q) {
        HomeTeleportTests test = new HomeTeleportTests(q);
        try {
            test.outbound();
            test.creativeSkipsCooldown();
            test.keptOverRelog();
            test.inbound();
        } finally {
            test.tidy();
        }
        q.note("went to Gielinor and back to the exact spot; the cooldown lasted over a relog, and Creative neither had nor ended it");
    }

    private void outbound() {
        q.gameMode(GameType.SURVIVAL);
        stand(X, Y, Z);
        q.input.hold(BOOK);
        long before = q.server(() -> now());
        cast();
        QaContext.equal(q.client(() -> q.mc.options.getCameraType()), CameraType.THIRD_PERSON_BACK, "camera while casting");
        q.client(() -> q.mc.options.setCameraType(CameraType.FIRST_PERSON));
        QaContext.equal(q.client(() -> q.mc.options.getCameraType()), CameraType.THIRD_PERSON_BACK, "camera after trying to change it");
        arriveIn(GielinorWorld.GIELINOR.toString());
        SavedReturn saved = q.server(() -> data().returnPoint());
        QaContext.check(saved != null, "no way back was saved");
        QaContext.equal(saved, new SavedReturn(OVERWORLD, X, Y, Z, YAW, PITCH), "the way back");
        q.server(() -> {
            ServerPlayer player = q.player();
            QaContext.check(Math.abs(player.getX()) <= ArrivalArea.RADIUS + 1 && Math.abs(player.getZ()) <= ArrivalArea.RADIUS + 1,
                    "arrived at " + player.position());
            QaContext.check(player.onGround() || !player.level().noCollision(player.getBoundingBox().move(0, -0.1, 0)),
                    "arrived in the air at " + player.position());
            QaContext.near(player.getHealth(), player.getMaxHealth(), 0, "health after arriving");
        });
        long wanted = before + HomeTeleportPhase.CAST_TICKS + HomeTeleportService.COOLDOWN_TICKS;
        QaContext.near(q.server(() -> data().cooldownUntil()), wanted, 20, "end of the cooldown");
        control();
        QaContext.equal(q.client(() -> q.mc.options.getCameraType()), CameraType.FIRST_PERSON, "camera once they have control again");
        cooldownShows(true, "after arriving");
        refused("cooldown");
        QaContext.equal(q.count(BOOK), 1, "books after using one");
    }

    /** Creative mode neither has the cooldown from survival nor ends it. */
    private void creativeSkipsCooldown() {
        long until = q.server(() -> data().cooldownUntil());
        q.gameMode(GameType.CREATIVE);
        cooldownShows(false, "in Creative");
        q.input.use();
        QaContext.equal(phase(), HomeTeleportPhase.CASTING, "using the book in Creative with a cooldown from survival");
        attackToStop();
        QaContext.equal(q.server(() -> data().cooldownUntil()), until, "the cooldown from survival, after Creative");
        q.gameMode(GameType.SURVIVAL);
        cooldownShows(true, "back in Survival");
        refused("cooldown");
    }

    private void keptOverRelog() {
        long until = q.server(() -> data().cooldownUntil());
        SavedReturn saved = q.server(() -> data().returnPoint());
        QaSuite.reopenWorld(q);
        q.waitClient("Gielinor after opening the world again", 400, () -> q.mc.level.dimension() == GielinorWorld.GIELINOR);
        QaContext.equal(q.server(() -> data().cooldownUntil()), until, "the cooldown after a relog");
        QaContext.equal(q.server(() -> data().returnPoint()), saved, "the way back after a relog");
        cooldownShows(true, "after a relog");
        refused("cooldown");
        // Neither this, which is what a waystone does, nor walking loses the way back.
        q.cmd("tp @s ~3 ~ ~2");
        q.ticks(5);
        QaContext.equal(q.server(() -> data().returnPoint()), saved, "the way back after a teleport within Gielinor");
    }

    private void inbound() {
        q.gameMode(GameType.CREATIVE);
        long until = q.server(() -> data().cooldownUntil());
        q.server(() -> q.player().getAbilities().flying = false);
        q.server(() -> q.player().onUpdateAbilities());
        groundInGielinor();
        cast();
        arriveIn(Level.OVERWORLD.toString());
        q.server(() -> {
            ServerPlayer player = q.player();
            QaContext.near(player.getX(), X, 1.0E-6, "x after returning");
            QaContext.near(player.getY(), Y, 1.0E-6, "y after returning");
            QaContext.near(player.getZ(), Z, 1.0E-6, "z after returning");
            QaContext.near(player.getYRot(), YAW, 0.01, "yaw after returning");
            QaContext.near(player.getXRot(), PITCH, 0.01, "pitch after returning");
            QaContext.check(data().returnPoint() == null, "the way back is still there after it was used");
            QaContext.equal(data().cooldownUntil(), until, "the cooldown after a teleport in Creative");
        });
        control();
        cooldownShows(false, "after a teleport in Creative");
    }

    // ---- What stops it ----

    static void cancelRules(QaContext q) throws IOException {
        HomeTeleportTests test = new HomeTeleportTests(q);
        try {
            test.refusals();
            test.interruptions();
            test.leavingAndDying();
        } finally {
            test.tidy();
        }
        q.note("refused in the air, in water and under a low roof; broken off by walking, attacking, damage, another item, a lost "
                + "book, the inventory, a push and death, each without a cooldown");
    }

    private void refusals() {
        q.gameMode(GameType.SURVIVAL);
        q.input.hold(BOOK);
        stand(X, Y, Z);
        q.setblock(2, (int) Y, 3, "minecraft:water");
        q.ticks(5);
        refused("ground");
        // With all that has flowed out of it.
        q.cmd("fill -8 " + (int) Y + " -8 12 " + (int) Y + " 12 minecraft:air");
        stand(X, Y, Z);
        q.cmd("fill 1 " + (int) (Y + 1) + " 2 3 " + (int) (Y + 1) + " 4 minecraft:stone_slab[type=top]");
        refused("room", "ground");
        q.cmd("fill 1 " + (int) (Y + 1) + " 2 3 " + (int) (Y + 1) + " 4 minecraft:air");
        q.gameMode(GameType.CREATIVE);
        q.server(() -> {
            q.player().getAbilities().flying = true;
            q.player().onUpdateAbilities();
        });
        q.input.moveTo(X, Y + 3, Z);
        refused("ground");
    }

    private void interruptions() {
        q.gameMode(GameType.SURVIVAL);
        broken("walking", () -> {
            key(q.mc.options.keyUp, true);
            q.ticks(4);
            key(q.mc.options.keyUp, false);
        });
        broken("attacking", q.input::attack);
        broken("damage", () -> q.cmd("damage @s 1 minecraft:generic"));
        broken("another item", () -> q.client(() -> KeyMapping.click(q.mc.options.keyHotbarSlots[4].getDefaultKey())));
        q.client(() -> KeyMapping.click(q.mc.options.keyHotbarSlots[0].getDefaultKey()));
        q.ticks(4);
        broken("a lost book", () -> q.cmd("clear @s " + BOOK));
        broken("the inventory", () -> q.client(() -> KeyMapping.click(q.mc.options.keyInventory.getDefaultKey())));
        q.input.closeScreen();
        broken("a push", () -> q.cmd("tp @s ~2 ~ ~"));
        q.server(() -> q.player().setHealth(q.player().getMaxHealth()));
    }

    private void leavingAndDying() {
        SavedReturn saved = new SavedReturn(OVERWORLD, X, Y, Z, YAW, PITCH);
        q.gameMode(GameType.CREATIVE);
        q.cmd("execute in wildycraft:gielinor run tp @s 0.5 200 0.5");
        q.waitClient("Gielinor", PATIENCE, () -> q.mc.level != null && q.mc.level.dimension() == GielinorWorld.GIELINOR);
        q.server(() -> data().setReturnPoint(saved));
        GielinorVisit.leave(q);
        QaContext.check(q.server(() -> data().returnPoint() == null), "leaving Gielinor by a command kept the way back");

        q.gameMode(GameType.SURVIVAL);
        long until = q.server(() -> now() + 5000);
        q.server(() -> {
            data().setReturnPoint(saved);
            data().setCooldownUntil(0);
        });
        q.gameRule("keepInventory", true);
        stand(X, Y, Z);
        q.input.hold(BOOK);
        cast();
        q.server(() -> data().setCooldownUntil(until));
        q.cmd("kill @s");
        q.waitClient("the death screen", 40, () -> q.mc.screen instanceof DeathScreen);
        QaContext.equal(phase(), HomeTeleportPhase.IDLE, "a cast after death");
        int old = q.server(() -> System.identityHashCode(q.player()));
        q.client(() -> q.mc.player.respawn());
        q.waitServer("the respawn", 100, () -> System.identityHashCode(q.player()) != old && q.player().isAlive());
        q.waitClient("the respawned player", 200, () -> q.mc.player != null && q.mc.player.isAlive() && q.mc.screen == null);
        QaContext.check(q.server(() -> data().returnPoint() == null), "death kept the way back");
        QaContext.equal(q.server(() -> data().cooldownUntil()), until, "the cooldown after death");
        cooldownShows(true, "after death");
    }

    /** Casts, breaks it off, and checks that nothing is left of it on either side. */
    private void broken(String how, Runnable action) {
        stand(X, Y, Z);
        q.input.hold(BOOK);
        cast();
        q.ticks(20);
        action.run();
        q.waitServer(how + " to break off the cast", 20, () -> data().phase() == HomeTeleportPhase.IDLE);
        q.waitClient(how + " to end it on the client", 20, () -> !HomeTeleportClient.INSTANCE.holdsCamera()
                && !HomeTeleportClient.INSTANCE.isBusy(q.mc.player));
        QaContext.equal(q.client(() -> q.mc.options.getCameraType()), CameraType.FIRST_PERSON, "camera after " + how);
        QaContext.check(q.server(() -> data().cooldownUntil() <= now()), how + " left a cooldown");
        QaContext.check(q.server(() -> data().returnPoint() == null), how + " saved a way back");
        q.ticks(12);
    }

    // ---- Where it ends when the way back is gone ----

    static void returnRules(QaContext q) throws Exception {
        HomeTeleportTests test = new HomeTeleportTests(q);
        try {
            test.unsafeReturn();
            test.withoutReturn();
            test.barred();
        } finally {
            q.cmd("execute in minecraft:overworld run spawnpoint @s 0 -60 0");
            test.tidy();
        }
        test.settings();
        q.note("unsafe, missing and barred ways back end on safe ground outside Gielinor");
    }

    private void unsafeReturn() {
        SavedReturn saved = new SavedReturn(OVERWORLD, X, Y, Z, YAW, PITCH);
        equalSpot(back(saved, Set.of()), X, Y, Z, "an untouched spot");
        q.cmd("fill 0 " + (int) Y + " 1 4 " + (int) (Y + 2) + " 5 minecraft:stone");
        String walled = back(saved, Set.of());
        QaContext.check(isSafe(walled) && !walled.contains(" " + X + " "), "a spot in stone led to " + walled);
        q.cmd("fill 0 " + (int) Y + " 1 4 " + (int) (Y + 2) + " 5 minecraft:air");
        q.cmd("fill 1 " + (int) Y + " 2 3 " + (int) Y + " 4 minecraft:lava");
        String burning = back(saved, Set.of());
        QaContext.check(isSafe(burning), "a spot in lava led to " + burning);
        q.cmd("fill -8 " + (int) Y + " -8 12 " + (int) Y + " 12 minecraft:air");
    }

    private void withoutReturn() {
        q.cmd("execute in minecraft:overworld run spawnpoint @s 6 -60 6");
        QaContext.check(back(null, Set.of()).startsWith(OVERWORLD + " 6.5 -59.9 6.5"), "no way back led to "
                + back(null, Set.of()) + ", not to the spawn point");
        SavedReturn gone = new SavedReturn("wildycraft:no_such_place", X, Y, Z, YAW, PITCH);
        QaContext.check(back(gone, Set.of()).startsWith(OVERWORLD + " 6.5 -59.9 6.5"), "a dimension that is gone led to "
                + back(gone, Set.of()));
        // A bed in Gielinor would never let them leave.
        q.cmd("execute in wildycraft:gielinor run spawnpoint @s 0 200 0");
        String home = back(null, Set.of());
        QaContext.check(home.startsWith(OVERWORLD) && isSafe(home), "a spawn point in Gielinor led to " + home);
    }

    private void barred() {
        SavedReturn nether = new SavedReturn("minecraft:the_nether", X, 200, Z, YAW, PITCH);
        String elsewhere = back(nether, Set.of("minecraft:the_nether"));
        QaContext.check(elsewhere.startsWith(OVERWORLD) && isSafe(elsewhere), "a barred dimension led to " + elsewhere);
        QaContext.check(!q.server(() -> (boolean) spots("isBarred", q.level(), Set.of())), "the Overworld is barred by default");
        QaContext.check(q.server(() -> (boolean) spots("isBarred", q.level(), Set.of(OVERWORLD))), "the settings do not bar the Overworld");
    }

    private void settings() throws IOException {
        Path file = Files.createTempFile("home_teleport", ".json");
        List<String> problems = new ArrayList<>();
        try {
            Files.writeString(file, "{\"barredDimensions\": [\"the_nether\", \"some_mod:moon\", 7, \"No Id\"]}");
            QaContext.equal(HomeTeleportSettings.read(file, problems::add), Set.of("minecraft:the_nether", "some_mod:moon"), "barred dimensions");
            QaContext.equal(problems.size(), 2, "problems told of in " + problems);
            for (String broken : List.of("{\"barredDimensions\": [", "[]", "{\"barredDimensions\": \"the_end\"}")) {
                problems.clear();
                Files.writeString(file, broken);
                QaContext.equal(HomeTeleportSettings.read(file, problems::add), Set.of(), "barred dimensions of " + broken);
                QaContext.equal(problems.size(), 1, "problems told of for " + broken + ": " + problems);
            }
        } finally {
            Files.delete(file);
        }
        QaContext.check(Files.isRegularFile(HomeTeleportSettings.file()), "the game did not write " + HomeTeleportSettings.file());
    }

    /** Where the book would take the player now, as "dimension x y z". */
    private String back(SavedReturn saved, Set<String> barred) {
        return q.server(() -> {
            Object to = spots("back", q.player(), saved, barred);
            return id((ServerLevel) QaReflect.call(to, "level")) + " " + QaReflect.call(to, "x") + " " + QaReflect.call(to, "y")
                    + " " + QaReflect.call(to, "z");
        });
    }

    private static void equalSpot(String found, double x, double y, double z, String what) {
        QaContext.equal(found, OVERWORLD + " " + x + " " + y + " " + z, what);
    }

    private boolean isSafe(String spot) {
        String[] parts = spot.split(" ");
        return q.server(() -> {
            BlockPos feet = BlockPos.containing(Double.parseDouble(parts[1]), Double.parseDouble(parts[2]), Double.parseDouble(parts[3]));
            ServerLevel level = q.level().getServer().overworld();
            return level.getBlockState(feet).isAir() && level.getBlockState(feet.above()).isAir()
                    && level.getBlockState(feet.below()).isSolidRender(/*? if <26.1 {*//*level, feet.below()*//*?}*/);
        });
    }

    private static Object spots(String name, Object... args) throws ReflectiveOperationException {
        Class<?> type = Class.forName(HomeTeleportService.class.getPackageName() + ".HomeTeleportSpots");
        for (Method method : type.getDeclaredMethods()) {
            if (method.getName().equals(name) && method.getParameterCount() == args.length) {
                method.setAccessible(true);
                return method.invoke(null, args);
            }
        }
        throw new NoSuchMethodException(name);
    }

    private static String id(ServerLevel level) throws ReflectiveOperationException {
        return (String) spots("id", level);
    }

    // ---- How it looks ----

    /** The whole of it, for a person to compare with the clip in prototypes/gielinor-home-teleport. */
    static void visuals(QaContext q) {
        HomeTeleportTests test = new HomeTeleportTests(q);
        // Long enough a view to see where they are, and gone before the next test.
        GielinorVisit.see(q, 6);
        try {
            test.stand(0.5, Y, 0.5);
            q.input.hold(BOOK);
            q.screenshot("home_teleport-held.png");
            test.cast();
            test.pictures("home_teleport-cast-", HomeTeleportPhase.CASTING, CAST_PICTURES);
            test.arriveIn(GielinorWorld.GIELINOR.toString());
            test.pictures("home_teleport-arrival-", HomeTeleportPhase.ARRIVING, ARRIVAL_PICTURES);
        } finally {
            GielinorVisit.see(q, GielinorVisit.USUAL_VIEW);
            test.tidy();
        }
    }

    /** Armor, a cape and raised plates bend with the reader, and left-handed readers do all of it the other way round. */
    static void gear(QaContext q) {
        HomeTeleportTests test = new HomeTeleportTests(q);
        try {
            test.wear("torva_full_helm", "torva_platebody", "torva_platelegs", "rune_boots");
            test.gearPictures("torva");
            test.wear("rune_med_helm", "rune_platebody", "rune_platelegs", "rune_boots");
            q.client(() -> q.mc.options.mainHand().set(HumanoidArm.LEFT));
            q.client(() -> q.mc.options.broadcastOptions());
            q.ticks(5);
            test.gearPictures("left");
        } finally {
            q.client(() -> q.mc.options.mainHand().set(HumanoidArm.RIGHT));
            q.client(() -> q.mc.options.broadcastOptions());
            test.tidy();
        }
    }

    private void wear(String head, String chest, String legs, String feet) {
        q.cmd("item replace entity @s armor.head with wildycraft:" + head, "item replace entity @s armor.chest with wildycraft:" + chest,
                "item replace entity @s armor.legs with wildycraft:" + legs, "item replace entity @s armor.feet with wildycraft:" + feet);
    }

    private void gearPictures(String name) {
        stand(0.5, Y, 0.5);
        q.input.hold(BOOK);
        cast();
        pictures("home_teleport-" + name + "-", HomeTeleportPhase.CASTING, GEAR_PICTURES);
        attackToStop();
        q.ticks(12);
    }

    private static Object reader(String field) {
        try {
            return QaReflect.get(QaReflect.get(HomeTeleportClient.INSTANCE, "reader"), field);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private void pictures(String name, HomeTeleportPhase phase, int[] ticks) {
        q.client(() -> QaCompat.clearToasts(q.mc));
        // The client's own time, which begins when it can show the place.
        for (int tick : ticks) {
            boolean own = phase != HomeTeleportPhase.ARRIVING || tick < HomeTeleportPhase.CONTROL_TICKS;
            q.waitClient(phase + " tick " + tick, 400, () -> own ? reader("phase") == phase && (int) reader("age") >= tick
                    : reader("phase") == HomeTeleportPhase.IDLE);
            q.captureFrame(name + tick + ".png", 1);
        }
    }

    // ---- Steps ----

    /** On the ground, still, and looking somewhere particular. */
    private void stand(double x, double y, double z) {
        q.server(() -> {
            q.player().getAbilities().flying = false;
            q.player().onUpdateAbilities();
        });
        q.input.moveTo(x, y, z);
        q.client(() -> {
            q.mc.player.setDeltaMovement(0, 0, 0);
            q.mc.player.setYRot(YAW);
            q.mc.player.setXRot(PITCH);
        });
        q.waitServer("standing still", 60, () -> q.player().onGround() && Math.abs(q.player().getYRot() - YAW) < 0.01
                && Math.abs(q.player().getXRot() - PITCH) < 0.01);
    }

    /** A flat place to sit, as walking may have led anywhere. */
    private void groundInGielinor() {
        q.server(() -> {
            BlockPos feet = q.player().blockPosition();
            ServerLevel level = ServerCompat.level(q.player());
            for (BlockPos pos : BlockPos.betweenClosed(feet.offset(-1, -1, -1), feet.offset(1, 2, 1))) {
                level.setBlockAndUpdate(pos, (pos.getY() < feet.getY() ? Blocks.DIRT
                        : Blocks.AIR).defaultBlockState());
            }
        });
        q.waitServer("the ground in Gielinor", 100, () -> q.player().onGround());
    }

    private void cast() {
        q.input.use();
        String refusal = q.client(() -> overlay());
        QaContext.check(phase() == HomeTeleportPhase.CASTING, "using the book did not begin a cast: " + refusal);
        q.waitClient("the cast on the client", 10, () -> HomeTeleportClient.INSTANCE.holdsCamera()
                && HomeTeleportClient.INSTANCE.isBusy(q.mc.player));
    }

    private void refused(String... reasons) {
        q.input.use();
        QaContext.equal(phase(), HomeTeleportPhase.IDLE, "using the book when it should refuse for " + reasons[0]);
        if (reasons[0].equals("cooldown")) {
            // The game does not even ask an item that is on cooldown.
            return;
        }
        String shown = q.client(() -> overlay());
        for (String reason : reasons) {
            if (shown.equals(Component.translatable("message.wildycraft.chronicle." + reason).getString())) {
                return;
            }
        }
        throw new QaContext.QaFailure("refused for " + String.join(" or ", reasons) + " with \"" + shown + "\"");
    }

    private String overlay() throws ReflectiveOperationException {
        Object message = QaReflect.get(q.mc.gui, "overlayMessageString");
        return message == null ? "" : ((Component) message).getString();
    }

    private void attackToStop() {
        q.input.attack();
        QaContext.equal(phase(), HomeTeleportPhase.IDLE, "the cast after an attack");
        q.ticks(12);
    }

    private void arriveIn(String dimension) {
        q.waitServer("the end of the cast", 400, () -> data().phase() != HomeTeleportPhase.CASTING);
        QaContext.equal(q.server(() -> q.player().level().dimension().toString()), dimension, "the dimension they arrived in");
        q.waitServer("the arrival", PATIENCE, () -> data().phase() != HomeTeleportPhase.HOLDING);
        q.waitClient("the arrival on the client", 200, () -> q.mc.level != null && q.mc.screen == null
                && q.mc.level.dimension().toString().equals(dimension));
    }

    private void control() {
        q.waitClient("control over their own player again", 200, () -> !HomeTeleportClient.INSTANCE.holdsCamera());
        q.waitServer("the end of the arrival", 200, () -> data().phase() == HomeTeleportPhase.IDLE);
    }

    private void cooldownShows(boolean wanted, String when) {
        q.waitServer("a cooldown " + wanted + " on the server's item " + when, 40, () -> onCooldown(q.player()) == wanted);
        q.waitClient("a cooldown " + wanted + " on the client's item " + when, 40, () -> onCooldown(q.mc.player) == wanted);
    }

    private static boolean onCooldown(Player player) {
        return player.getCooldowns().isOnCooldown(HomeTeleportContent.CHRONICLE.get()/*? if >=26.1 {*/.getDefaultInstance()/*?}*/);
    }

    private void key(KeyMapping key, boolean down) {
        q.client(() -> KeyMapping.set(key.getDefaultKey(), down));
    }

    private void tidy() {
        q.client(() -> {
            KeyMapping.releaseAll();
        });
        q.gameRule("keepInventory", false);
        q.input.closeScreen();
        q.server(() -> {
            data().setReturnPoint(null);
            data().setCooldownUntil(0);
        });
        GielinorVisit.leave(q);
        q.gameMode(GameType.CREATIVE);
        q.client(() -> KeyMapping.click(q.mc.options.keyHotbarSlots[0].getDefaultKey()));
        q.ticks(4);
    }

    private HomeTeleportPhase phase() {
        return q.server(() -> data().phase());
    }

    private HomeTeleportData data() {
        return HomeTeleportService.data(q.player());
    }

    private long now() {
        return q.level().getServer().overworld().getGameTime();
    }
}
