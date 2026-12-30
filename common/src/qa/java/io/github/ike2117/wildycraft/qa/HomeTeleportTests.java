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
import io.github.ike2117.wildycraft.world.teleport.net.HomeTeleportSyncPayload;
import java.io.IOException;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.function.Supplier;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
//? if >=26.1 {
import net.minecraft.core.registries.Registries;
//?}
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ServerGamePacketListener;
//? if >=26.1 {
import net.minecraft.network.protocol.game.ServerboundAttackPacket;
//?} else {
/*import net.minecraft.network.protocol.game.ServerboundInteractPacket;
*///?}
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
//? if >=26.1 {
import net.minecraft.resources.Identifier;
//?}
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
//? if >=1.21 {
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.Attributes;
//?}
//? if >=26.1 {
import net.minecraft.world.entity.animal.pig.Pig;
//?} else {
/*import net.minecraft.world.entity.animal.Pig;
*///?}
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RespawnAnchorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
//? if >=26.1 {
import net.minecraft.world.level.storage.LevelData;
//?}
import net.minecraft.world.phys.AABB;

/** The Chronicle: there and back again, what stops it, where it takes a player whose way back is gone, and how it looks. */
final class HomeTeleportTests {
    private static final String BOOK = "wildycraft:chronicle";
    private static final String SPOTS = HomeTeleportService.class.getPackageName() + ".HomeTeleportSpots";
    private static final String OVERWORLD = "minecraft:overworld";
    private static final double X = 2.25;
    private static final double Y = QaSuite.FLOOR + 1;
    private static final double Z = 3.75;
    private static final int QUIETLY = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    /** In the castle, where people arrive, how far around that a place is looked for on the same floor, and how far at all. */
    private static final BlockPos COURT = new BlockPos(-5, 1, 0);
    private static final int COURT_RADIUS = 8;
    private static final int COURT_REACH = 16;
    private static final int HILL = 11;
    private static final float YAW = 37;
    private static final float PITCH = 12;
    /** Loading Gielinor takes real time, in which many ticks pass. */
    private static final int PATIENCE = 6000;
    /** Where the corners of four chunks meet, far from everybody. */
    private static final int CORNER_X = 4016;
    private static final int CORNERS = 4;
    /** A world border that runs between two chunks. */
    private static final int EDGE = 4800;
    /** One around Gielinor's origin that leaves out the castle. */
    private static final int CLOSE_BORDER = 40;
    private static final int[] CAST_PICTURES = {4, 24, 45, 65, 85, 105, 122, 140, 158, 172, 190, 215, 235, 246, 252};
    private static final int[] ARRIVAL_PICTURES = {4, 14, 26, 38, 50, 62, 74, 90};
    private static final int[] GEAR_PICTURES = {45, 105, 172};

    private final QaContext q;
    /** What was where this test has put ground in Gielinor to stand on, only for the server thread. */
    private final Map<BlockPos, BlockState> platform = new LinkedHashMap<>();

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
            LumbridgeCastle castle = LumbridgeCastle.find(ServerCompat.level(player));
            QaContext.equal(player.blockPosition(), castle.at(COURT), "the court of the castle, where they arrived");
            QaContext.near(Mth.wrapDegrees(player.getYRot() - castle.site().river().toYRot()), 0, 0.01, "the way they look, from that to the keep");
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
        attacksOfAnyClient();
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

    /** What a changed client may send without a word that it wants to stop, with the book in the other hand. */
    private void attacksOfAnyClient() {
        q.cmd("summon minecraft:pig 2.25 " + (int) Y + " 5.75 {NoAI:1b,Silent:1b,Invulnerable:1b,Tags:[\"teleport_target\"]}");
        int pig = q.server(() -> q.level().getEntitiesOfClass(Pig.class, new AABB(BlockPos.containing(X, Y, 5.75)).inflate(1)).get(0).getId());
        q.waitClient("the pig", 40, () -> q.mc.level.getEntity(pig) != null);
        for (String weapon : List.of("minecraft:iron_sword", "wildycraft:abyssal_whip", EquipmentTests.SCYTHE)) {
            brokenBySending("an attack with " + weapon, weapon, () -> attackPacket(q.mc.level.getEntity(pig)));
        }
        brokenBySending("mining", "minecraft:iron_pickaxe", () -> new ServerboundPlayerActionPacket(
                ServerboundPlayerActionPacket.Action.START_DESTROY_BLOCK, BlockPos.containing(X, Y - 1, Z + 1), Direction.UP));
        //? if >=26.1 {
        brokenBySending("a stab at the air", "minecraft:iron_spear", () -> new ServerboundPlayerActionPacket(
                ServerboundPlayerActionPacket.Action.STAB, BlockPos.ZERO, Direction.DOWN));
        //?}
        endOfMiningKeepsCast();
        q.cmd("kill @e[tag=teleport_target]", "item replace entity @s weapon.offhand with minecraft:air");
    }

    /** Mining that ends or is given up only after the cast began is no new attack. */
    private void endOfMiningKeepsCast() {
        stand(X, Y, Z);
        q.input.hold("minecraft:stick");
        q.cmd("item replace entity @s weapon.offhand with " + BOOK);
        cast();
        for (ServerboundPlayerActionPacket.Action action : List.of(ServerboundPlayerActionPacket.Action.ABORT_DESTROY_BLOCK,
                ServerboundPlayerActionPacket.Action.STOP_DESTROY_BLOCK)) {
            q.client(() -> q.mc.player.connection.send(
                    new ServerboundPlayerActionPacket(action, BlockPos.containing(X, Y - 1, Z + 1), Direction.UP)));
            q.ticks(10);
            QaContext.equal(phase(), HomeTeleportPhase.CASTING, "the cast after " + action);
        }
        attackToStop();
    }

    private static Packet<ServerGamePacketListener> attackPacket(Entity target) {
        //? if >=26.1 {
        return new ServerboundAttackPacket(target.getId());
        //?} else {
        /*return ServerboundInteractPacket.createAttackPacket(target, false);
        *///?}
    }

    private void brokenBySending(String how, String weapon, Supplier<Packet<ServerGamePacketListener>> packet) {
        stand(X, Y, Z);
        q.input.hold("minecraft:stick");
        q.cmd("item replace entity @s weapon.offhand with " + BOOK);
        cast();
        // Only now, as nobody can begin with the scythe, which takes both hands.
        q.input.hold(weapon);
        q.ticks(20);
        QaContext.equal(phase(), HomeTeleportPhase.CASTING, "the cast before " + how);
        q.client(() -> q.mc.player.connection.send(packet.get()));
        ended(how);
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
        ended(how);
    }

    private void ended(String how) {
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
            test.unloadedReturn();
            test.chunksBeyondBorder();
            test.bedsAtBorder();
            test.farSideOfBorder();
            //? if >=1.21 {
            test.brokenBed();
            //?}
            test.highestAndLowest();
            test.unsafeReturn();
            test.withoutReturn();
            test.barred();
            test.sizes();
            test.bareGround();
            test.nowhereToGo();
        } finally {
            q.cmd("execute in minecraft:overworld run spawnpoint @s 0 -60 0");
            test.tidy();
        }
        test.settings();
        q.note("unsafe, missing and barred ways back end on safe ground outside Gielinor, with room for players of any size, or nowhere "
                + "if there is none, which costs nothing; arrivals prefer bare ground");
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
        //? if >=26.1 {
        spawnElsewhere();
        //?}
    }

    //? if >=26.1 {
    /** From 26.1 the world's spawn can be in any dimension, and its coordinates mean nothing in another one. */
    private void spawnElsewhere() {
        BlockPos spawn = new BlockPos(400, 60, 400);
        q.server(() -> {
            ServerLevel nether = level(Level.NETHER);
            nether.getChunk(spawn);
            for (BlockPos pos : BlockPos.betweenClosed(spawn.offset(-1, -1, -1), spawn.offset(1, 2, 1))) {
                nether.setBlockAndUpdate(pos, (pos.getY() < spawn.getY() ? Blocks.STONE : Blocks.AIR).defaultBlockState());
            }
        });
        q.cmd("execute in minecraft:the_nether run setworldspawn 400 60 400");
        q.ticks(2);
        try {
            QaContext.equal(back(null, Set.of()), "minecraft:the_nether 400.5 60.0 400.5", "a world's spawn in the Nether");
            String home = back(null, Set.of("minecraft:the_nether"));
            QaContext.check(home.startsWith(OVERWORLD) && isSafe(home) && Double.parseDouble(home.split(" ")[1]) < 100,
                    "a world's spawn in a barred Nether led to " + home);
            // As after the mod that the dimension came from was removed.
            q.server(() -> q.level().getServer().setRespawnData(LevelData.RespawnData.of(
                    ResourceKey.create(Registries.DIMENSION, Identifier.parse("wildycraft:no_such_place")), spawn, 0, 0)));
            QaContext.equal(back(null, Set.of()), home, "a world's spawn in a dimension that is gone");
        } finally {
            q.cmd("setworldspawn 0 " + (int) Y + " 0");
            q.ticks(2);
        }
    }
    //?}

    private void barred() {
        SavedReturn nether = new SavedReturn("minecraft:the_nether", X, 200, Z, YAW, PITCH);
        String elsewhere = back(nether, Set.of("minecraft:the_nether"));
        QaContext.check(elsewhere.startsWith(OVERWORLD) && isSafe(elsewhere), "a barred dimension led to " + elsewhere);
        QaContext.check(!q.server(() -> (boolean) spots("isBarred", q.level(), Set.of())), "the Overworld is barred by default");
        QaContext.check(q.server(() -> (boolean) spots("isBarred", q.level(), Set.of(OVERWORLD))), "the settings do not bar the Overworld");
    }

    /** Taller and wider players need more room, and nothing that harms them at their sides. */
    private void sizes() {
        SavedReturn saved = new SavedReturn(OVERWORLD, X, Y, Z, YAW, PITCH);
        int floor = (int) Y;
        q.cmd("fill 0 " + (floor + 2) + " 1 4 " + (floor + 2) + " 5 minecraft:stone");
        QaContext.check(fits(0.6, 1.8), "a usual player does not fit below a ceiling of two blocks");
        QaContext.check(!fits(0.9, 2.7), "a player of 2.7 blocks fits below a ceiling of two");
        double wide = 2 * (X - Math.floor(X));
        q.cmd("setblock 1 " + floor + " 3 minecraft:stone");
        QaContext.check(fits(wide, 1.8) && fits((float) wide + 1.0E-7, 1.8), "a player right beside a wall does not fit");
        QaContext.check(!fits(wide + 0.1, 1.8), "a player fits into a wall");
        q.cmd("setblock 1 " + floor + " 3 minecraft:air");
        QaContext.check(fits(0.3, 0.9), "a small player does not fit below a ceiling of two blocks");
        //? if >=1.21 {
        q.server(() -> Objects.requireNonNull(q.player().getAttribute(Attributes.SCALE)).setBaseValue(1.5));
        try {
            q.waitServer("the player to grow", 40, () -> q.player().getBbHeight() > 2.6);
            String high = back(saved, Set.of());
            String[] at = high.split(" ");
            QaContext.check(q.server(() -> q.level().noCollision(q.player().getDimensions(Pose.STANDING).makeBoundingBox(
                    Double.parseDouble(at[1]), Double.parseDouble(at[2]), Double.parseDouble(at[3])))), "a large player was led into blocks, to " + high);
        } finally {
            q.server(() -> Objects.requireNonNull(q.player().getAttribute(Attributes.SCALE)).setBaseValue(1));
        }
        q.waitServer("the player to shrink", 40, () -> q.player().getBbHeight() < 1.9);
        //?}
        equalSpot(back(saved, Set.of()), X, Y, Z, "a usual player below a ceiling of two blocks");
        q.cmd("fill 0 " + (floor + 2) + " 1 4 " + (floor + 2) + " 5 minecraft:air", "setblock 3 " + floor + " 3 minecraft:fire");
        QaContext.check(fits(0.6, 1.8), "fire beside a usual player counts");
        QaContext.check(!fits(1.8, 1.8), "fire within a wide player does not count");
        q.cmd("setblock 3 " + floor + " 3 minecraft:air");
    }

    private boolean fits(double width, double height) {
        return q.server(() -> {
            return (boolean) spots("isSafe", q.level(), X, Y, Z, body(width, height));
        });
    }

    private static Object body(double width, double height) throws ReflectiveOperationException {
        Constructor<?> body = Class.forName(SPOTS + "$Body").getDeclaredConstructor(double.class, double.class);
        body.setAccessible(true);
        return body.newInstance(width, height);
    }

    /** Grass would hide the circle, so ground without any comes first, however far from the middle, but grass is better than nothing. */
    private void bareGround() {
        stand(6.5, Y, 6.5);
        grow(1, 0);
        QaContext.equal(arrival(), OVERWORLD + " -1.5 " + Y + " -1.5", "the arrival with one bare place");
        grow(1, 2);
        QaContext.equal(arrival(), OVERWORLD + " -6.5 " + Y + " 5.5", "the arrival with a larger bare place farther off");
        grow(0, 0);
        String grassy = arrival();
        QaContext.check(!grassy.equals("null"), "no arrival where grass grows everywhere");
        q.cmd("fill -10 " + (int) Y + " -10 10 " + (int) Y + " 10 minecraft:air");
        QaContext.equal(arrival(), OVERWORLD + " 0.5 " + Y + " 0.5", "the arrival on bare ground");
    }

    /** Plants all around but for the squares about two places, which are so many blocks to each side of them; none for 0. */
    private void grow(int near, int far) {
        q.server(() -> {
            for (BlockPos pos : BlockPos.betweenClosed(-10, (int) Y, -10, 10, (int) Y, 10)) {
                boolean bare = near > 0 && Math.max(Math.abs(pos.getX() + 2), Math.abs(pos.getZ() + 2)) <= near
                        || far > 0 && Math.max(Math.abs(pos.getX() + 7), Math.abs(pos.getZ() - 5)) <= far;
                // Without telling the neighbours, as the floor is not one that ferns grow on.
                q.level().setBlock(pos, (bare ? Blocks.AIR : Blocks.FERN).defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        });
    }

    private String arrival() {
        return q.server(() -> {
            Object body = Class.forName(SPOTS + "$Body").getDeclaredMethod("of", ServerPlayer.class);
            ((Method) body).setAccessible(true);
            return describe(spots("arrival", q.level(), ((Method) body).invoke(null, q.player()), YAW, PITCH));
        });
    }

    /** Barred ends and a world without a safe place: whoever casts stays, and keeps the way back and the book ready. */
    private void nowhereToGo() {
        Set<String> gielinor = Set.of("wildycraft:gielinor");
        stand(X, Y, Z);
        // The game may say for a moment longer that they stand where they were before.
        q.ticks(10);
        QaContext.equal(refusal(gielinor), "message.wildycraft.chronicle.barred_gielinor", "going to a barred Gielinor");
        QaContext.equal(refusal(Set.of(OVERWORLD)), "message.wildycraft.chronicle.barred", "leaving a barred Overworld");
        QaContext.equal(refusal(Set.of()), "null", "going with nothing barred");
        stays("a Gielinor barred during the cast", null, gielinor);
        stays("an Overworld barred during the cast", null, Set.of(OVERWORLD));

        q.gameMode(GameType.CREATIVE);
        q.cmd("execute in wildycraft:gielinor run tp @s 0.5 200 0.5");
        q.waitClient("Gielinor", PATIENCE, () -> q.mc.level != null && q.mc.level.dimension() == GielinorWorld.GIELINOR);
        q.gameMode(GameType.SURVIVAL);
        q.cmd("spawnpoint @s 0 200 0");
        groundInGielinor();
        q.ticks(10);
        SavedReturn saved = new SavedReturn(OVERWORLD, X, Y, Z, YAW, PITCH);
        equalSpot(back(saved, gielinor), X, Y, Z, "the way out of a barred Gielinor");
        QaContext.equal(refusal(gielinor), "null", "leaving a barred Gielinor");
        QaContext.equal(back(saved, Set.of(OVERWORLD)), "null", "the way back with the Overworld barred");
        stays("a barred Overworld", saved, Set.of(OVERWORLD));
        preloadsWithinBorder();
        outsideBorder(() -> {
            QaContext.equal(back(saved, Set.of()), "null", "the way back with nothing safe around the world's spawn");
            stays("no safe place at the world's spawn", saved, Set.of());
        });
        equalSpot(back(saved, Set.of()), X, Y, Z, "the way back once it is safe again");
    }

    /** With all of the Overworld that matters outside of the world's border. */
    private void outsideBorder(Runnable action) {
        // Narrower than a player at the middle of a block, as before 26.1 the game moves the spawn to the middle of the border.
        withBorder(Level.OVERWORLD, 5000, 1, action);
    }

    private String refusal(Set<String> barred) {
        return q.server(() -> {
            Object message = hidden(HomeTeleportService.class, "refusal", q.player(), data(), now(), barred);
            return message instanceof Component text && text.getContents() instanceof TranslatableContents contents ? contents.getKey() : "null";
        });
    }

    /** Ends a cast at once, which must lead nowhere and cost nothing. */
    private void stays(String why, SavedReturn saved, Set<String> barred) {
        q.server(() -> {
            HomeTeleportData data = data();
            data.setReturnPoint(saved);
            data.setCooldownUntil(0);
            QaReflect.call(data, "anchor", q.player());
            QaReflect.call(data, "begin", HomeTeleportPhase.CASTING);
            Level before = q.player().level();
            hidden(HomeTeleportService.class, "travel", q.player(), data, barred);
            QaContext.check(q.player().level() == before, why + " did not keep the player where they were");
            QaContext.equal(data.phase(), HomeTeleportPhase.IDLE, "the stage after " + why);
            QaContext.equal(data.returnPoint(), saved, "the way back after " + why);
            QaContext.equal(data.cooldownUntil(), 0L, "the cooldown after " + why);
        });
    }

    // ---- The court of Lumbridge Castle ----

    /** Whatever players have done to the court, whoever arrives is safe, and as close to its middle as that allows. */
    static void lumbridgeArrival(QaContext q) {
        HomeTeleportTests test = new HomeTeleportTests(q);
        try {
            q.server(() -> test.changedCourt(LumbridgeCastle.find(level(q))));
            q.server(() -> test.withoutCastle(LumbridgeCastle.find(level(q))));
            test.crowdedCourt();
            // It begins right beside the chunk with the middle of the castle, but has a part of the place for arrivals.
            test.withBorder(GielinorWorld.GIELINOR, CLOSE_BORDER + 1, 2 * CLOSE_BORDER, () -> q.server(() -> {
                QaContext.equal(spots("aroundArrival", level(q)), BlockPos.ZERO, "what is loaded with the castle beyond the border");
                String found = describe(test.arrivalAt(level(q)));
                String[] parts = found.split(" ");
                QaContext.check(parts.length == 4 && Math.abs(Double.parseDouble(parts[1])) <= ArrivalArea.RADIUS + 1
                        && Math.abs(Double.parseDouble(parts[3])) <= ArrivalArea.RADIUS + 1, "with the castle beyond the border, the arrival is " + found);
            }));
        } finally {
            test.tidy();
        }
    }

    private static ServerLevel level(QaContext q) {
        return GielinorMap.level(q);
    }

    private Object arrivalAt(ServerLevel level) throws ReflectiveOperationException {
        return spots("arrival", level, body(0.6, 1.8), YAW, PITCH);
    }

    private void changedCourt(LumbridgeCastle castle) throws ReflectiveOperationException {
        ServerLevel level = level(q);
        BlockPos court = castle.at(COURT);
        QaContext.equal(feet(level), court, "the arrival in the court as it was built");
        QaContext.near((float) QaReflect.call(arrivalAt(level), "yaw"), castle.site().river().toYRot(), 0.01, "the way they look");
        changed(level, court.offset(-1, 0, -1), court.offset(1, 3, 1), Blocks.STONE, () -> sameFloor(level, court, "beside a block of stone"));
        changed(level, court.offset(-COURT_RADIUS, 4, -COURT_RADIUS), court.offset(COURT_RADIUS, 4, COURT_RADIUS), Blocks.STONE,
                () -> QaContext.equal(feet(level), court, "the arrival below a roof"));
        changed(level, court.offset(-3, -3, -3), court.offset(3, -1, 3), Blocks.AIR, () -> sameFloor(level, court, "beside a pit"));
        changed(level, court.offset(-3, -1, -3), court.offset(3, 0, 3), Blocks.LAVA, () -> sameFloor(level, court, "beside lava"));
        changed(level, court.offset(-COURT_RADIUS, 0, -COURT_RADIUS), court.offset(COURT_RADIUS, 1, COURT_RADIUS), Blocks.STONE,
                () -> QaContext.equal(feet(level), court.above(2), "the arrival on a court that was filled up"));
        changed(level, court.offset(-COURT_RADIUS, -COURT_REACH - 1, -COURT_RADIUS), court.offset(COURT_RADIUS, COURT_REACH + 2, COURT_RADIUS), Blocks.LAVA, () -> {
            BlockPos feet = feet(level);
            int away = Math.max(Math.abs(feet.getX() - court.getX()), Math.abs(feet.getZ() - court.getZ()));
            // On one of the walls or beyond them.
            QaContext.check(away <= COURT_REACH && level.getBlockState(feet).getFluidState().isEmpty()
                    && level.getBlockState(feet.below()).isFaceSturdy(level, feet.below(), Direction.UP),
                    "with the whole court full of lava, the arrival is at " + feet.toShortString() + ", " + away + " blocks away");
        });
        QaContext.equal(feet(level), court, "the arrival after all was put back");
    }

    /** As in a world whose land there is older than the castle and its level ground: a hill with a cave at the height where that would be. */
    private void withoutCastle(LumbridgeCastle castle) throws ReflectiveOperationException {
        ServerLevel level = level(q);
        BlockPos middle = castle.site().middle();
        ChunkAccess chunk = level.getChunk(middle);
        Map<Structure, StructureStart> starts = new HashMap<>(chunk.getAllStarts());
        chunk.setAllStarts(Map.of());
        try {
            changed(level, middle.offset(-COURT_RADIUS, 0, -COURT_RADIUS), middle.offset(COURT_RADIUS, HILL, COURT_RADIUS), Blocks.STONE,
                    () -> changed(level, middle.offset(-3, 0, -3), middle.offset(3, 2, 3), Blocks.AIR, () -> {
                        BlockPos feet = feet(level);
                        int away = Math.max(Math.abs(feet.getX() - middle.getX()), Math.abs(feet.getZ() - middle.getZ()));
                        QaContext.check(away <= COURT_RADIUS && feet.getY() > middle.getY() + HILL
                                && feet.getY() == level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, feet.getX(), feet.getZ()),
                                "without a castle, the arrival on a hill around " + middle.toShortString() + " is at " + feet.toShortString());
                    }));
        } finally {
            chunk.setAllStarts(starts);
        }
        QaContext.equal(feet(level), castle.at(COURT), "the arrival once the castle is back");
    }

    /** Not a place in the air or in something that harms, as the look for one has checked, but on the court's own floor. */
    private void sameFloor(ServerLevel level, BlockPos court, String what) throws ReflectiveOperationException {
        BlockPos feet = feet(level);
        QaContext.check(feet.getY() == court.getY() && !feet.equals(court) && feet.distManhattan(court) <= 2 * COURT_RADIUS,
                "the arrival " + what + " is at " + feet.toShortString() + " and not close to " + court.toShortString());
        QaContext.check(level.getBlockState(feet).getFluidState().isEmpty() && level.getBlockState(feet.below()).isFaceSturdy(level, feet.below(), Direction.UP),
                "the arrival " + what + " is not safe at " + feet.toShortString());
    }

    private BlockPos feet(ServerLevel level) throws ReflectiveOperationException {
        Object to = arrivalAt(level);
        QaContext.check(to != null, "no arrival at all");
        return BlockPos.containing((double) QaReflect.call(to, "x"), (double) QaReflect.call(to, "y"), (double) QaReflect.call(to, "z"));
    }

    /** Fills a box for as long as something is checked, all within one tick, so that nothing flows or falls. What chests hold stays. */
    private static void changed(ServerLevel level, BlockPos from, BlockPos to, Block block, QaServerContext.Action check) throws ReflectiveOperationException {
        Map<BlockPos, BlockState> before = new LinkedHashMap<>();
        for (BlockPos pos : BlockPos.betweenClosed(from, to)) {
            if (level.getBlockEntity(pos) == null) {
                before.put(pos.immutable(), level.getBlockState(pos));
            }
        }
        try {
            before.keySet().forEach(pos -> level.setBlock(pos, block.defaultBlockState(), QUIETLY));
            check.run();
        } catch (ReflectiveOperationException | RuntimeException e) {
            throw e;
        } catch (Exception e) {
            throw new IllegalStateException(e);
        } finally {
            before.forEach((pos, state) -> level.setBlock(pos, state, QUIETLY));
        }
    }

    /** Somebody who stands in the middle has the next one land beside them. */
    private void crowdedCourt() {
        BlockPos court = q.server(() -> LumbridgeCastle.find(level(q)).at(COURT));
        q.cmd("execute in wildycraft:gielinor run tp @s " + (court.getX() + 0.5) + " " + court.getY() + " " + (court.getZ() + 0.5));
        q.waitClient("Gielinor", PATIENCE, () -> q.mc.level != null && q.mc.level.dimension() == GielinorWorld.GIELINOR);
        q.server(() -> {
            BlockPos feet = feet(level(q));
            QaContext.check(feet.getY() == court.getY() && feet.distSqr(court) >= 9, "with somebody at " + court.toShortString() + " the next one arrives at "
                    + feet.toShortString());
        });
        GielinorVisit.leave(q);
    }

    // ---- The player's own game ----

    static void clientRules(QaContext q) {
        HomeTeleportTests test = new HomeTeleportTests(q);
        try {
            test.oneClock();
            test.reusedCircle();
            test.stuckWatcher();
            test.watchedAgain();
            test.shownOnce();
            test.castIds();
            test.trackedWhileMoving();
            test.replacedLevel();
            test.disconnected();
            q.client(HomeBendTests::nested);
            q.client(HomeBendTests::broken);
            q.client(HomeBendTests::worn);
        } finally {
            test.tidy();
        }
        q.note("the veil keeps to the circle's clock; an arrival is shown once, however slow the server is; another level or a disconnect gives back the camera and the keys; bent parts within "
                + "bent parts and errors while drawing leave nothing behind; plates get one bent form for each limb");
    }

    /** The server's word on how far the cast is moves the circle and the light over the screen alike. */
    private void oneClock() {
        stand(X, Y, Z);
        q.input.hold(BOOK);
        cast();
        q.ticks(20);
        q.client(() -> {
            int far = HomeTeleportPhase.CAST_TICKS - 1;
            Object circle = QaReflect.call(HomeTeleportClient.INSTANCE, "find", q.mc.player.getId(), q.mc.level);
            QaReflect.call(HomeTeleportClient.INSTANCE, "receive", new HomeTeleportSyncPayload(q.mc.player.getId(),
                    (int) QaReflect.call(circle, "castId"), HomeTeleportPhase.CASTING.ordinal(), far, X, Y, Z, YAW));
            QaContext.equal(QaReflect.call(circle, "age"), far, "the circle's time");
            QaContext.equal(reader("age"), far, "the reader's time");
            float veil = (float) QaReflect.call(QaReflect.get(HomeTeleportClient.INSTANCE, "reader"), "veil", 0F);
            QaContext.check(veil > 0.5F, "the veil is only at " + veil + " just before the end");
        });
        attackToStop();
    }

    /** A circle drawn for one player and then for another, who is not there yet to look at. */
    private void reusedCircle() {
        q.client(() -> {
            HomeTeleportClient client = HomeTeleportClient.INSTANCE;
            int somebody = Integer.MAX_VALUE;
            QaReflect.call(client, "receive", new HomeTeleportSyncPayload(somebody, 1, HomeTeleportPhase.CASTING.ordinal(), 0, X, Y, Z, YAW));
            Object circle = QaReflect.call(client, "find", somebody, q.mc.level);
            QaReflect.set(circle, "scale", 3F);
            QaReflect.set(circle, "slim", true);
            QaReflect.set(circle, "leftHanded", true);
            QaReflect.call(client, "receive", new HomeTeleportSyncPayload(somebody, 1, HomeTeleportPhase.IDLE.ordinal(), 0, X, Y, Z, YAW));
            QaReflect.call(client, "receive", new HomeTeleportSyncPayload(somebody - 1, 1, HomeTeleportPhase.CASTING.ordinal(), 0, X, Y, Z, YAW));
            QaContext.check(QaReflect.call(client, "find", somebody - 1, q.mc.level) == circle, "the circle was not used again");
            QaContext.equal(List.of(QaReflect.get(circle, "scale"), QaReflect.get(circle, "slim"), QaReflect.get(circle, "leftHanded")),
                    List.of(1F, false, false), "size, slim arms and left hand of the next player");
            QaReflect.call(circle, "clear");
        });
    }

    /**
     * A game that was stuck for a second shows somebody else's arrival as far as it really is, however many ticks it makes up for, and
     * whether it got stuck after it had heard of the arrival or just before.
     */
    private void stuckWatcher() {
        q.client(() -> {
            HomeTeleportClient client = HomeTeleportClient.INSTANCE;
            int somebody = Integer.MAX_VALUE;
            long second = 1_000_000_000L;
            for (boolean before : new boolean[] {false, true}) {
                QaReflect.call(client, "receive", new HomeTeleportSyncPayload(somebody, 1, HomeTeleportPhase.ARRIVING.ordinal(), 0, X, Y, Z, YAW,
                        System.nanoTime() - (before ? second : 0)));
                Object circle = QaReflect.call(client, "find", somebody, q.mc.level);
                if (!before) {
                    QaReflect.set(circle, "began", (long) QaReflect.get(circle, "began") - second);
                }
                for (int i = 0; i < 10; i++) {
                    QaReflect.call(circle, "advance", false, false);
                    int age = (int) QaReflect.call(circle, "age");
                    QaContext.check(age >= 20 && age <= 26, "an arrival that began a second ago is at tick " + age + " after " + (i + 1)
                            + " ticks, stuck before hearing of it: " + before);
                }
                QaReflect.call(circle, "clear");
            }
        });
    }

    /**
     * The server tells a watcher who comes back into range how far an arrival is by its own count, which may be ahead of the one here
     * or behind it. The circle keeps to the clock, so that no sound is heard twice or left out.
     */
    private void watchedAgain() {
        q.client(() -> {
            HomeTeleportClient client = HomeTeleportClient.INSTANCE;
            int somebody = Integer.MAX_VALUE;
            for (int elapsed : new int[] {HomeTeleportPhase.CONTROL_TICKS, 0}) {
                QaReflect.call(client, "receive", new HomeTeleportSyncPayload(somebody, 1, HomeTeleportPhase.ARRIVING.ordinal(), 0, X, Y, Z, YAW));
                Object circle = QaReflect.call(client, "find", somebody, q.mc.level);
                QaReflect.set(circle, "began", (long) QaReflect.get(circle, "began") - 1_000_000_000L);
                QaReflect.call(circle, "advance", false, false);
                int age = (int) QaReflect.call(circle, "age");
                QaReflect.call(client, "receive", new HomeTeleportSyncPayload(somebody, 1, HomeTeleportPhase.ARRIVING.ordinal(), elapsed, X + 1, Y, Z, YAW));
                QaContext.equal(QaReflect.call(circle, "age"), age, "an arrival at tick " + age + " after the server said " + elapsed);
                QaContext.equal(QaReflect.get(circle, "x"), X + 1, "where that arrival is");
                QaReflect.call(circle, "advance", false, false);
                int next = (int) QaReflect.call(circle, "age");
                QaContext.check(next > age && next <= age + 6, "that arrival went on from tick " + age + " to " + next);
                QaReflect.call(circle, "clear");
            }
        });
    }

    /**
     * On a slow server an arrival is over here long before it is there. Whoever comes back into range is told of it again, and sees
     * nothing that this game has shown already, but does see the next arrival of that player, and one they come across halfway.
     */
    private void shownOnce() {
        q.client(() -> {
            int somebody = Integer.MAX_VALUE;
            arriving(somebody, 1, 0);
            equalAge(somebody, 0, "a new arrival");
            later(somebody, 2);
            int age = age(somebody);
            QaContext.check(age >= 40 && age <= 46, "an arrival that began two seconds ago is at tick " + age);
            // Another level and back again.
            Object circle = circle(somebody);
            QaReflect.set(circle, "level", null);
            QaReflect.call(HomeTeleportClient.INSTANCE, "tick", q.mc);
            equalAge(somebody, -1, "an arrival in a level that is gone");
            arriving(somebody, 1, 20);
            QaContext.check(age(somebody) >= age, "an arrival went back from tick " + age + " to " + age(somebody));
            later(somebody, 4);
            equalAge(somebody, -1, "an arrival that is over");
            for (int elapsed : new int[] {50, 99}) {
                arriving(somebody, 1, elapsed);
                equalAge(somebody, -1, "an arrival that was over, after the server said " + elapsed);
            }
            // The circles that others use meanwhile make no difference.
            arriving(somebody - 1, 1, 50);
            equalAge(somebody - 1, 50, "an arrival first seen halfway");
            arriving(somebody, 1, 60);
            equalAge(somebody, -1, "an arrival that was over, while another goes on");
            for (int elapsed : new int[] {0, 50}) {
                arriving(somebody, 2 + elapsed, elapsed);
                equalAge(somebody, elapsed, "another arrival of the same player");
                later(somebody, 6);
                equalAge(somebody, -1, "that arrival at its end");
            }
            QaReflect.call(circle(somebody - 1), "clear");
            Object arrivals = QaReflect.get(HomeTeleportClient.INSTANCE, "arrivals");
            int most = (int) QaReflect.get(arrivals, "MOST");
            for (int i = 0; i < 3 * most; i++) {
                QaReflect.call(arrivals, "keep", somebody - 2, i, 0L, i);
            }
            int last = 3 * most - 1;
            QaContext.equal(QaReflect.call(arrivals, "age", QaReflect.call(arrivals, "find", somebody - 2, last)), last, "the latest that is kept");
            QaContext.equal(QaReflect.call(arrivals, "find", somebody - 2, last - most), -1, "where one is kept that had to make room");
            QaReflect.call(arrivals, "clear");
        });
    }

    private void arriving(int entityId, int castId, int elapsed) throws ReflectiveOperationException {
        QaReflect.call(HomeTeleportClient.INSTANCE, "receive",
                new HomeTeleportSyncPayload(entityId, castId, HomeTeleportPhase.ARRIVING.ordinal(), elapsed, X, Y, Z, YAW));
    }

    private Object circle(int entityId) throws ReflectiveOperationException {
        return QaReflect.call(HomeTeleportClient.INSTANCE, "find", entityId, q.mc.level);
    }

    /** How far the teleport of that player is here, or -1 if none is shown. */
    private int age(int entityId) throws ReflectiveOperationException {
        Object circle = circle(entityId);
        return circle == null ? -1 : (int) QaReflect.call(circle, "age");
    }

    private void equalAge(int entityId, int wanted, String what) throws ReflectiveOperationException {
        QaContext.equal(age(entityId), wanted, "the tick of " + what);
    }

    /** One tick, so many seconds later for that arrival. */
    private void later(int entityId, int seconds) throws ReflectiveOperationException {
        Object circle = circle(entityId);
        QaReflect.set(circle, "began", (long) QaReflect.get(circle, "began") - seconds * 1_000_000_000L);
        QaReflect.call(HomeTeleportClient.INSTANCE, "tick", q.mc);
    }

    /** The server tells its clients of each cast by another number. */
    private void castIds() {
        List<Integer> ids = new ArrayList<>();
        for (int i = 0; i < 2; i++) {
            stand(X, Y, Z);
            q.input.hold(BOOK);
            cast();
            q.ticks(4);
            ids.add(q.client(() -> (int) QaReflect.call(circle(q.mc.player.getId()), "castId")));
            QaContext.equal(ids.get(i), q.server(() -> (int) QaReflect.call(data(), "castId")), "the cast that the client shows");
            attackToStop();
        }
        QaContext.check(!ids.get(0).equals(ids.get(1)), "two casts have the same number " + ids);
    }

    /** Whoever starts to see a player in the middle of being moved hears nothing about the place that player left. */
    private void trackedWhileMoving() {
        stand(X, Y, Z);
        for (boolean moving : new boolean[] {true, false}) {
            q.server(() -> {
                HomeTeleportData data = data();
                QaReflect.call(data, "anchor", q.player());
                QaReflect.call(data, "begin", HomeTeleportPhase.CASTING);
                QaReflect.call(data, "setTravelling", moving);
                HomeTeleportService.onStartTracking(q.player(), q.player());
                QaReflect.call(data, "setTravelling", false);
                QaReflect.call(data, "begin", HomeTeleportPhase.IDLE);
            });
            q.ticks(4);
            QaContext.equal(q.client(() -> HomeTeleportClient.INSTANCE.isBusy(q.mc.player)), !moving,
                    "a cast shown to somebody who starts to see it, with its player on the move: " + moving + ";");
        }
        q.client(() -> QaReflect.call(HomeTeleportClient.INSTANCE, "stop", q.mc));
    }

    /** Another mod takes them to another dimension without anybody telling the cast. */
    private void replacedLevel() {
        double high = 100;
        q.server(() -> {
            for (ServerLevel level : List.of(q.level(), Objects.requireNonNull(q.level().getServer().getLevel(Level.END)))) {
                level.getChunk(12, 12);
                for (BlockPos pos : BlockPos.betweenClosed(198, 99, 198, 202, 99, 202)) {
                    level.setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState());
                }
            }
        });
        q.cmd("tp @s 200.5 100 200.5");
        q.waitClient("the platform", 200, () -> q.mc.level.getBlockState(new BlockPos(200, 99, 200)).is(Blocks.STONE));
        stand(200.5, high, 200.5);
        q.input.hold(BOOK);
        cast();
        q.ticks(20);
        q.server(() -> {
            QaReflect.call(data(), "setTravelling", true);
            try {
                q.cmd("execute in minecraft:the_end run tp @s 200.5 100 200.5");
            } finally {
                QaReflect.call(data(), "setTravelling", false);
            }
            QaContext.equal(data().phase(), HomeTeleportPhase.CASTING, "the cast that nobody told");
        });
        q.waitClient("the End", 400, () -> q.mc.level != null && q.mc.level.dimension() == Level.END);
        q.waitClient("control in the End", 60, () -> !HomeTeleportClient.INSTANCE.holdsCamera());
        QaContext.check(q.client(() -> (int) reader("astray")) > 0, "something else than the new level ended the cast");
        QaContext.equal(q.client(() -> q.mc.options.getCameraType()), CameraType.FIRST_PERSON, "camera after a new level");
        q.waitServer("the server to hear of it", 40, () -> data().phase() == HomeTeleportPhase.IDLE);
        GielinorVisit.leave(q);
        q.server(() -> {
            for (BlockPos pos : BlockPos.betweenClosed(198, 99, 198, 202, 99, 202)) {
                q.level().setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
            }
        });
    }

    private void disconnected() {
        stand(X, Y, Z);
        q.input.hold(BOOK);
        cast();
        q.ticks(20);
        QaSuite.reopenWorld(q);
        QaContext.check(q.client(() -> !HomeTeleportClient.INSTANCE.holdsCamera()), "the camera is still held after a disconnect");
        QaContext.equal(q.client(() -> q.mc.options.getCameraType()), CameraType.FIRST_PERSON, "camera after a disconnect");
        QaContext.equal(phase(), HomeTeleportPhase.IDLE, "the cast after a disconnect");
    }

    private void settings() throws Exception {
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
            problems.clear();
            Files.writeString(file, "{broken");
            QaContext.check(!HomeTeleportSettings.save(file, List.of("the_nether"), problems::add),
                    "saving over a corrupt file should fail");
            QaContext.equal(problems.size(), 1, "corrupt save problems: " + problems);
            QaContext.equal(Files.readString(file), "{broken", "corrupt home_teleport file must not be overwritten");
            Files.deleteIfExists(file);
            problems.clear();
            QaContext.check(HomeTeleportSettings.save(file, List.of("the_nether", "some_mod:moon", "", "the_nether"), problems::add),
                    "saving valid barred dimensions should succeed");
            QaContext.equal(problems.size(), 0, "no save problems expected: " + problems);
            QaContext.equal(HomeTeleportSettings.read(file, problems::add),
                    Set.of("minecraft:the_nether", "some_mod:moon"), "saved barred dimensions");
            QaContext.equal(problems.size(), 0, "no problems reading saved barred dimensions: " + problems);
            String saved = Files.readString(file);
            QaContext.check(!HomeTeleportSettings.save(file, List.of("the_end", "the nether"), problems::add),
                    "saving an invalid dimension should fail");
            QaContext.equal(problems.size(), 1, "problems with an invalid dimension: " + problems);
            QaContext.equal(Files.readString(file), saved, "the file after an invalid dimension");
        } finally {
            Files.deleteIfExists(file);
        }
        QaContext.check(Files.isRegularFile(HomeTeleportSettings.file()), "the game did not write " + HomeTeleportSettings.file());
    }

    /**
     * Ways back into chunks that are not loaded, where four of them meet. At each place only one of the four decides, as
     * it has the only ground or the only wall, so none may be left out when the game looks at ground and room.
     */
    private void unloadedReturn() {
        q.server(() -> {
            for (int site = 0; site < 2 * CORNERS; site++) {
                prepareCorner(site);
            }
        });
        q.waitServer("the chunks of the ways back to unload", 600, () -> {
            for (int site = 0; site < 2 * CORNERS; site++) {
                if (cornersLoaded(site) > 0) {
                    return false;
                }
            }
            return true;
        });
        for (int site = 0; site < 2 * CORNERS; site++) {
            int number = site;
            int z = cornerZ(site);
            String exact = OVERWORLD + " " + (double) CORNER_X + " " + Y + " " + (double) z;
            SavedReturn saved = new SavedReturn(OVERWORLD, CORNER_X, Y, z, YAW, PITCH);
            boolean walled = site >= CORNERS;
            // In one go, as the chunks would not stay away from a player for long.
            String found = q.server(() -> {
                QaContext.equal(cornersLoaded(number), 0, "chunks loaded before the way back to " + exact);
                return describe(spots("back", q.player(), saved, Set.of()));
            });
            String where = "with the only " + (walled ? "wall" : "ground") + " in unloaded chunk " + site % CORNERS + " of four";
            QaContext.check(found.equals(exact) != walled, "the way back " + where + " led to " + found);
        }
    }

    private static int cornerZ(int site) {
        return 128 * (site + 1);
    }

    /** The first sites have ground in one chunk only, the others ground in all four and a block at the height of the head in one. */
    private void prepareCorner(int site) {
        ServerLevel level = q.level();
        for (int corner = 0; corner < CORNERS; corner++) {
            BlockPos ground = new BlockPos(CORNER_X - corner % 2, QaSuite.FLOOR, cornerZ(site) - corner / 2);
            boolean chosen = corner == site % CORNERS;
            if (site < CORNERS) {
                level.setBlock(ground, (chosen ? Blocks.STONE : Blocks.AIR).defaultBlockState(), Block.UPDATE_CLIENTS);
            } else if (chosen) {
                level.setBlock(ground.above(2), Blocks.STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        }
    }

    private int cornersLoaded(int site) {
        int loaded = 0;
        for (int corner = 0; corner < CORNERS; corner++) {
            loaded += isLoaded(q.level(), CORNER_X - corner % 2, cornerZ(site) - corner / 2) ? 1 : 0;
        }
        return loaded;
    }

    private static boolean isLoaded(ServerLevel level, int x, int z) {
        return level.getChunkSource().getChunkNow(x >> 4, z >> 4) != null;
    }

    // ---- The world's border ----

    /** Looking for a place never loads a chunk that lies beyond the border, and still finds one right inside of it. */
    private void chunksBeyondBorder() {
        withBorder(Level.OVERWORLD, 0, 2 * EDGE, () -> {
            // The place itself is outside, but there is ground two blocks away.
            SavedReturn beside = new SavedReturn(OVERWORLD, EDGE + 1.5, Y, 1032.5, YAW, PITCH);
            keepsOut(Level.OVERWORLD, EDGE, 1032, "a way back just beyond the border",
                    OVERWORLD + " " + (EDGE - 0.5) + " " + Y + " 1030.5", () -> describe(spots("back", q.player(), beside, Set.of())));
            keepsOut(Level.OVERWORLD, EDGE, 1160, "a look for plants beside the border", "true",
                    () -> spots("isBare", q.level(), new BlockPos(EDGE - 2, (int) Y, 1160), 2).toString());
            // As close as the look for safe ground goes, but a bed is only used where it stands.
            q.cmd("spawnpoint @s " + (EDGE + 3) + " " + (int) Y + " 1352");
            keepsOut(Level.OVERWORLD, EDGE + 3, 1352, "a spawn point right beyond the border", null,
                    () -> describe(spots("back", q.player(), null, Set.of())));
            q.cmd("spawnpoint @s " + (EDGE + 50) + " " + (int) Y + " 1288");
            keepsOut(Level.OVERWORLD, EDGE + 50, 1288, "a spawn point far beyond the border", null,
                    () -> describe(spots("back", q.player(), null, Set.of())));
        });
        //? if >=26.1 {
        spawnBeyondBorder();
        //?}
        withBorder(Level.NETHER, 40_000, 1, () -> keepsOut(Level.NETHER, 0, 0, "an arrival with the border elsewhere", "null",
                () -> describe(spots("arrival", level(Level.NETHER), body(0.6, 1.8), YAW, PITCH))));
    }

    /** Beds and anchors in the last chunk within the border work, but nothing looks for a place beside them beyond it. */
    private void bedsAtBorder() {
        int bedZ = 1736;
        int anchorZ = 1864;
        BlockPos head = new BlockPos(EDGE - 1, (int) Y, bedZ);
        BlockPos anchor = new BlockPos(EDGE - 1, 201, anchorZ);
        int quietly = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
        q.server(() -> {
            BlockState bed = Blocks.RED_BED.defaultBlockState().setValue(BedBlock.FACING, Direction.SOUTH);
            q.level().setBlock(head.north(), bed.setValue(BedBlock.PART, BedPart.FOOT), quietly);
            q.level().setBlock(head, bed.setValue(BedBlock.PART, BedPart.HEAD), quietly);
            ServerLevel nether = level(Level.NETHER);
            for (BlockPos pos : BlockPos.betweenClosed(anchor.offset(-3, -1, -3), anchor.offset(0, -1, 3))) {
                nether.setBlock(pos, Blocks.STONE.defaultBlockState(), quietly);
            }
            nether.setBlock(anchor, Blocks.RESPAWN_ANCHOR.defaultBlockState().setValue(RespawnAnchorBlock.CHARGE, 1), quietly);
            // The game looks at all four sides before the corners, so at the one beyond the border before it finds a corner within.
            for (Direction side : List.of(Direction.NORTH, Direction.WEST, Direction.SOUTH)) {
                nether.setBlock(anchor.relative(side), Blocks.STONE.defaultBlockState(), quietly);
                nether.setBlock(anchor.relative(side).above(), Blocks.STONE.defaultBlockState(), quietly);
            }
        });
        // Whoever looked to the west as they went to bed gets up on the east side, if they can.
        q.cmd("spawnpoint @s " + (EDGE - 1) + " " + (int) Y + " " + bedZ + " 90"/*? if >=26.1 {*/ + " 0"/*?}*/);
        withBorder(Level.OVERWORLD, 0, 2 * EDGE, () -> besideBorder(Level.OVERWORLD, head, "a bed"));
        q.cmd("execute in minecraft:the_nether run spawnpoint @s " + (EDGE - 1) + " 201 " + anchorZ);
        withBorder(Level.NETHER, 0, 2 * EDGE, () -> besideBorder(Level.NETHER, anchor, "an anchor"));
        q.server(() -> {
            QaContext.equal(level(Level.NETHER).getBlockState(anchor).getValue(RespawnAnchorBlock.CHARGE), 1, "the anchor's charge");
            q.level().setBlock(head, Blocks.AIR.defaultBlockState(), quietly);
            q.level().setBlock(head.north(), Blocks.AIR.defaultBlockState(), quietly);
        });
    }

    private void besideBorder(ResourceKey<Level> dimension, BlockPos block, String what) {
        keepsOut(dimension, EDGE, block.getZ(), what + " beside the border", "true", () -> {
            Object to = spots("back", q.player(), null, Set.of());
            String found = describe(to);
            QaContext.check(to != null && QaReflect.call(to, "level") == level(dimension), what + " beside the border led to " + found);
            QaContext.check(Math.abs((double) QaReflect.call(to, "x") - block.getX()) < 3
                    && Math.abs((double) QaReflect.call(to, "z") - block.getZ()) < 3, what + " beside the border led to " + found);
            return "true";
        });
    }

    /** What reaches exactly to the far sides of the border would touch the next chunk. */
    private void farSideOfBorder() {
        q.server(() -> {
            WorldBorder border = new WorldBorder();
            border.setSize(2 * EDGE);
            QaContext.check((boolean) spots("isWithin", border, new AABB(-EDGE, 0, -EDGE, -EDGE + 1, 2, -EDGE + 1)), "the near corner is out");
            QaContext.check((boolean) spots("isWithin", border, new AABB(EDGE - 1, 0, EDGE - 1, EDGE - 0.001, 2, EDGE - 0.001)),
                    "the far corner is out");
            QaContext.check(!(boolean) spots("isWithin", border, new AABB(EDGE - 1, 0, 0, EDGE, 2, 1)), "the first block beyond the east is in");
            QaContext.check(!(boolean) spots("isWithin", border, new AABB(0, 0, EDGE - 1, 1, 2, EDGE)), "the first block beyond the south is in");
        });
    }

    //? if >=1.21 {
    /** A blocked bed in a dimension that is fine, while the one with the world's spawn is barred, so that no chunk there matters. */
    private void brokenBed() {
        q.server(() -> {
            ServerLevel nether = level(Level.NETHER);
            nether.getChunk(25, 25);
            for (int y = 200; y < 203; y++) {
                nether.setBlockAndUpdate(new BlockPos(408, y, 408), Blocks.STONE.defaultBlockState());
            }
        });
        q.cmd("execute in minecraft:the_nether run spawnpoint @s 408 200 408", "setworldspawn 4008 " + (int) Y + " 4008");
        //? if <26.1 {
        /*// Or the chunks around the world's spawn never unload.
        q.cmd("gamerule spawnChunkRadius 0");
        *///?}
        try {
            keepsOut(Level.OVERWORLD, 4008, 4008, "a blocked bed with the world's spawn barred", "null",
                    () -> describe(spots("back", q.player(), null, Set.of(OVERWORLD))));
        } finally {
            //? if <26.1 {
            /*q.cmd("gamerule spawnChunkRadius 2");
            *///?}
            q.cmd("setworldspawn 0 " + (int) Y + " 0");
            q.ticks(2);
        }
    }
    //?}

    /** On top of the highest block that there can be, and on a slab at the very bottom. Both are places to cast at. */
    private void highestAndLowest() {
        int highest = 255;
        BlockPos middle = new BlockPos(600, 0, 600);
        q.server(() -> {
            ServerLevel end = level(Level.END);
            end.getChunk(middle);
            end.setBlockAndUpdate(middle, Blocks.STONE_SLAB.defaultBlockState());
            end.setBlockAndUpdate(middle.above(highest), Blocks.STONE.defaultBlockState());
        });
        try {
            for (double y : new double[] {0.5, highest + 1}) {
                SavedReturn saved = new SavedReturn("minecraft:the_end", 600.5, y, 600.5, YAW, PITCH);
                QaContext.equal(back(saved, Set.of()), "minecraft:the_end 600.5 " + y + " 600.5", "the way back to a height of " + y);
            }
        } finally {
            q.server(() -> {
                level(Level.END).setBlockAndUpdate(middle, Blocks.AIR.defaultBlockState());
                level(Level.END).setBlockAndUpdate(middle.above(highest), Blocks.AIR.defaultBlockState());
            });
        }
    }

    //? if >=26.1 {
    /** The game only moves the world's spawn within a border that has changed when the next tick comes. */
    private void spawnBeyondBorder() {
        q.cmd("spawnpoint @s " + (EDGE + 50) + " " + (int) Y + " 1288", "setworldspawn " + (EDGE + 1) + " " + (int) Y + " 1416");
        q.ticks(2);
        try {
            withBorder(Level.OVERWORLD, 0, WorldBorder.MAX_SIZE, () -> keepsOut(Level.OVERWORLD, EDGE + 1, 1416,
                    "a world's spawn that the border has just left out", "null", () -> {
                        level(Level.OVERWORLD).getWorldBorder().setSize(2 * EDGE);
                        return describe(spots("back", q.player(), null, Set.of()));
                    }));
        } finally {
            q.cmd("setworldspawn 0 " + (int) Y + " 0");
            q.ticks(2);
        }
    }
    //?}

    /** Looks for a place while the chunk of a block is not loaded, which must still be so afterwards. Any result will do for null. */
    private void keepsOut(ResourceKey<Level> dimension, int x, int z, String what, String wanted, Callable<String> search) {
        q.waitServer("no chunk before " + what, 600, () -> !isLoaded(level(dimension), x, z));
        String found = q.server(() -> {
            String result = search.call();
            QaContext.check(!isLoaded(level(dimension), x, z), what + " loaded a chunk beyond the border");
            return result;
        });
        if (wanted != null) {
            QaContext.equal(found, wanted, what);
        }
    }

    /** From Gielinor, the other end only begins to load if it is within the border. */
    private void preloadsWithinBorder() {
        withBorder(Level.OVERWORLD, 0, 2 * EDGE, () -> {
            q.server(() -> {
                preload(EDGE + 80.5);
                preload(EDGE - 79.5);
            });
            q.waitServer("the way back within the border to load", 200, () -> isLoaded(q.level(), EDGE - 80, 1544));
            q.ticks(20);
            QaContext.check(q.server(() -> !isLoaded(q.level(), EDGE + 80, 1544)), "a way back beyond the border was loaded ahead");
            q.server(() -> preload(EDGE - 7.5));
            q.waitServer("the way back beside the border to load", 200, () -> isLoaded(q.level(), EDGE - 8, 1544)
                    && isLoaded(q.level(), EDGE - 56, 1592) && isLoaded(q.level(), EDGE - 8, 1496));
            q.ticks(20);
            QaContext.check(q.server(() -> !isLoaded(q.level(), EDGE, 1544) && !isLoaded(q.level(), EDGE + 32, 1544)),
                    "a way back beside the border loaded chunks beyond it");
        });
        q.server(() -> data().setReturnPoint(null));
    }

    private void preload(double x) throws ReflectiveOperationException {
        data().setReturnPoint(new SavedReturn(OVERWORLD, x, Y, 1544.5, YAW, PITCH));
        hidden(HomeTeleportService.class, "preload", q.player(), data());
    }

    private ServerLevel level(ResourceKey<Level> dimension) {
        return Objects.requireNonNull(q.level().getServer().getLevel(dimension));
    }

    private void withBorder(ResourceKey<Level> dimension, double center, double size, Runnable action) {
        q.server(() -> {
            WorldBorder border = level(dimension).getWorldBorder();
            border.setCenter(center, center);
            border.setSize(size);
        });
        try {
            action.run();
        } finally {
            q.server(() -> {
                WorldBorder border = level(dimension).getWorldBorder();
                border.setCenter(0, 0);
                border.setSize(WorldBorder.MAX_SIZE);
            });
        }
    }

    /** Where the book would take the player now, as "dimension x y z", or "null". */
    private String back(SavedReturn saved, Set<String> barred) {
        return q.server(() -> {
            return describe(spots("back", q.player(), saved, barred));
        });
    }

    private static String describe(Object to) throws ReflectiveOperationException {
        return to == null ? "null" : id((ServerLevel) QaReflect.call(to, "level")) + " " + QaReflect.call(to, "x") + " " + QaReflect.call(to, "y")
                + " " + QaReflect.call(to, "z");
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
        return hidden(Class.forName(SPOTS), name, args);
    }

    private static Object hidden(Class<?> type, String name, Object... args) throws ReflectiveOperationException {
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
                platform.putIfAbsent(pos.immutable(), level.getBlockState(pos));
            }
            for (BlockPos pos : BlockPos.betweenClosed(feet.offset(-1, -1, -1), feet.offset(1, 2, 1))) {
                level.setBlock(pos, (pos.getY() < feet.getY() ? Blocks.DIRT : Blocks.AIR).defaultBlockState(), QUIETLY);
            }
        });
        q.waitServer("the ground in Gielinor", 100, () -> q.player().onGround());
    }

    /** Or the next arrival would find a hole in the court. */
    private void clearPlatform() {
        ServerLevel gielinor = q.level().getServer().getLevel(GielinorWorld.GIELINOR);
        if (gielinor != null) {
            platform.forEach((pos, block) -> gielinor.setBlock(pos, block, QUIETLY));
        }
        platform.clear();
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
            clearPlatform();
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
