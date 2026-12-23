package io.github.ike2117.wildycraft.qa;

import dev.architectury.event.events.client.ClientPlayerEvent;
import io.github.ike2117.wildycraft.client.prayer.ClientPrayer;
import io.github.ike2117.wildycraft.prayer.PrayerData;
import io.github.ike2117.wildycraft.prayer.PrayerService;
import io.github.ike2117.wildycraft.prayer.PrayerSlot;
import io.github.ike2117.wildycraft.prayer.PrayerXp;
import io.github.ike2117.wildycraft.prayer.net.PrayerNetwork;
import io.github.ike2117.wildycraft.prayer.platform.PrayerPlatform;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.WinScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;

/** Prayer data through real deaths, portals and the End credits, watched on both sides the whole time. */
final class PrayerRespawnTests {
    private static final int LEVEL = 43;
    private static final int POINTS = 37;
    private static final double DRAIN = 0.25;
    /** Looks per check; each takes at least one tick. A dead player is removed from the world after 20 ticks. */
    private static final int LOOKS_AWAY = 25;
    private static final int LOOKS_BACK = 5;
    /** Vanilla protects a respawned player from damage this long, which must not reach the next test. */
    private static final int SPAWN_PROTECTION = 60;
    private static final int ATTACK_MASK = PrayerSlot.ATTACK.bit();
    private static final int PROTECT_MASK = PrayerSlot.PROTECT_FROM_MELEE.bit() | PrayerSlot.DEFENCE.bit() | ATTACK_MASK;
    /** Every compared field but the book flag, which follows. */
    private static final String WANTED = "level " + LEVEL + ", " + (double) PrayerXp.xpForLevel(LEVEL) + " XP, " + POINTS
            + " points, " + DRAIN + " drained, inactive, preset 3 of " + presets() + ", book ";

    private final QaContext q;
    private final List<String> problems = new ArrayList<>();
    /**
     * What the client showed for each new player it got, while still handling the packet that made it. The server's
     * resync comes in a later packet, so a tick between the two sees this. Client thread only.
     */
    private final List<String> newPlayers = new ArrayList<>();

    private PrayerRespawnTests(QaContext q) {
        this.q = q;
    }

    static void respawning(QaContext q) {
        PrayerRespawnTests test = new PrayerRespawnTests(q);
        ClientPlayerEvent.ClientPlayerRespawn listener = (old, player) -> test.newPlayers.add(test.shown());
        q.client(() -> ClientPlayerEvent.CLIENT_PLAYER_RESPAWN.register(listener));
        try {
            test.death(true);
            test.death(false);
            test.dimensions();
        } finally {
            q.client(() -> ClientPlayerEvent.CLIENT_PLAYER_RESPAWN.unregister(listener));
            q.gameRule("keepInventory", false);
            q.ticks(SPAWN_PROTECTION);
        }
        QaContext.check(test.problems.isEmpty(), String.join("; ", test.problems));
        q.note("level, XP, points, drain, presets and the Tome slot kept on both sides through death with and without "
                + "keepInventory, the Nether, an End portal and the End credits");
    }

    /** Dies with prayers on, stays on the death screen, then respawns with its button's request. */
    private void death(boolean keepInventory) {
        String what = keepInventory ? "death with keepInventory" : "death";
        q.gameRule("keepInventory", keepInventory);
        prepare();
        q.gameMode(GameType.SURVIVAL);
        PrayerTests.toggle(q, true);
        q.server(() -> {
            PrayerData data = PrayerService.data(q.player());
            data.setPoints(POINTS);
            data.setDrainAccumulator(DRAIN);
            q.cmd("kill @s");
        });
        q.waitClient("the death screen", 40, () -> q.mc.screen instanceof DeathScreen);
        q.waitClient("prayers off on the client", 40, () -> !PrayerPlatform.getPrayerData(q.mc.player).active()
                && PrayerPlatform.getPrayerData(q.mc.player).bookEquipped() == keepInventory);
        watch(what + ", on the death screen", keepInventory, LOOKS_AWAY);
        boolean removed = q.server(() -> q.player().isRemoved() && !q.player().isAlive());
        QaContext.check(removed, "the dead player should have left the world by now");
        savedCorrectly(what);
        respawn(what, keepInventory);
    }

    /** Visits the Nether, goes to the End through a portal and returns through the credits. */
    private void dimensions() {
        prepare();
        q.cmd("execute in minecraft:the_nether run tp @s 0.5 200 0.5");
        arrive(Level.NETHER.toString(), "the Nether");
        q.cmd("execute in minecraft:overworld run tp @s 0.5 -60 0.5");
        arrive(Level.OVERWORLD.toString(), "the return from the Nether");
        q.cmd("setblock ~ ~ ~ minecraft:end_portal");
        arrive(Level.END.toString(), "the End");
        q.server(() -> q.level().setBlockAndUpdate(new BlockPos(0, QaSuite.FLOOR + 1, 0), Blocks.AIR.defaultBlockState()));

        q.cmd("setblock ~ ~ ~ minecraft:end_portal");
        q.waitClient("the End credits", 100, () -> q.mc.screen instanceof WinScreen);
        // The credits pause a singleplayer server. Without them the player waits as on a multiplayer server.
        q.client(() -> q.mc.setScreen((Screen) null));
        watch("the End credits", true, LOOKS_AWAY);
        QaContext.check(q.server(() -> q.player().isRemoved()), "the player should be in no world during the credits");
        savedCorrectly("the End credits");
        respawn("the return from the End", true);
        activeThroughTheEnd();
    }

    /** Prayers stay on through the End, so their effects must too. The credits only show the first time. */
    private void activeThroughTheEnd() {
        // Beside the portal left at the middle of the platform.
        q.cmd("execute in minecraft:the_end run tp @s 98.5 49 2.5");
        arrive(Level.END.toString(), "the second visit to the End");
        PrayerTests.toggle(q, true);
        q.cmd("setblock ~ ~ ~ minecraft:end_portal");
        q.waitServer("the second return from the End", 200, () -> q.player().isAlive()
                && Level.OVERWORLD.toString().equals(q.player().level().dimension().toString()));
        q.ticks(30);
        String first = q.client(() -> String.join("; ", newPlayers));
        if (!first.contains(", active, ") || !first.endsWith(", overhead 3")) {
            problems.add("returning from the End with prayers on: the client's new player started with " + first);
        }
        boolean server = q.server(() -> PrayerService.data(q.player()).active());
        boolean client = q.client(() -> PrayerPlatform.getPrayerData(q.mc.player).active());
        boolean bonus = q.server(() -> {
            AttributeInstance attack = q.player().getAttribute(Attributes.ATTACK_DAMAGE);
            return attack != null && attack.getModifier(PrayerService.MELEE_MODIFIER) != null;
        });
        if (!server || !client || !bonus) {
            problems.add("returning from the End with prayers on: on for the server " + server + ", for the client "
                    + client + ", melee bonus " + bonus);
        }
        PrayerTests.toggle(q, false);
    }

    private void prepare() {
        PrayerTests.setup(q, LEVEL, POINTS);
        PrayerTests.equipBook(q);
        PrayerTests.setPreset(q, 3, PROTECT_MASK);
        q.server(() -> {
            ServerPlayer player = q.player();
            PrayerData data = PrayerService.data(player);
            PrayerService.updatePreset(player, data, 1, "Boss", ATTACK_MASK);
            data.setDrainAccumulator(DRAIN);
            PrayerNetwork.sync(player);
        });
        q.waitClient("the prepared data", 40, () -> describe(ClientPrayer.data(q.mc)).equals(WANTED + true));
    }

    private void arrive(String dimension, String what) {
        q.waitServer(what, 200, () -> dimension.equals(q.player().level().dimension().toString()));
        q.waitClient(what, 200, () -> q.mc.player != null
                && dimension.equals(q.mc.player.level().dimension().toString()) && !q.mc.player.isRemoved());
        q.ticks(20);
        checkNewPlayer(what, true);
        watch(what, true, LOOKS_BACK);
    }

    private void respawn(String what, boolean book) {
        int old = q.server(() -> System.identityHashCode(q.player()));
        q.client(() -> q.mc.player.respawn());
        q.waitServer("the respawn", 100, () -> System.identityHashCode(q.player()) != old && q.player().isAlive());
        q.waitClient("the respawned player", 200, () -> q.mc.player != null && q.mc.player.isAlive()
                && !q.mc.player.isRemoved() && q.mc.screen == null);
        q.ticks(20);
        checkNewPlayer(what + ", respawning", book);
        watch(what + ", after respawning", book, LOOKS_BACK);
        boolean equipped = q.server(() -> PrayerPlatform.isPrayerBookEquipped(q.player()));
        if (equipped != book) {
            problems.add(what + ": book in the Tome slot " + equipped);
        }
        q.gameMode(GameType.CREATIVE);
        q.cmd("execute in minecraft:overworld run tp @s 0.5 -60 0.5");
        q.clearDrops();
    }

    /** The client must have got one new player since the last call, and that one must have started with the data. */
    private void checkNewPlayer(String when, boolean book) {
        String seen = q.client(() -> {
            String all = String.join("; ", newPlayers);
            newPlayers.clear();
            return all;
        });
        String wanted = WANTED + book + ", overhead 0";
        if (!seen.equals(wanted)) {
            problems.add(when + ": the client's new player started with " + (seen.isEmpty() ? "nothing seen" : seen));
        }
    }

    private String shown() {
        PrayerData data = ClientPrayer.data(q.mc);
        return describe(data) + (data == null ? "" : ", overhead " + data.overhead());
    }

    /** Compares both sides with what the player should have, over some ticks. */
    private void watch(String when, boolean book, int looks) {
        String wanted = WANTED + book;
        int wrongServer = 0;
        int wrongClient = 0;
        String lastServer = "";
        String lastClient = "";
        for (int i = 0; i < looks; i++) {
            q.ticks(1);
            String server = q.server(() -> describe(PrayerService.data(q.player())));
            String client = q.client(() -> describe(ClientPrayer.data(q.mc)));
            if (!server.equals(wanted)) {
                wrongServer++;
                lastServer = server;
            }
            if (!client.equals(wanted)) {
                wrongClient++;
                lastClient = client;
            }
        }
        report(when, "server", wrongServer, looks, lastServer);
        report(when, "client", wrongClient, looks, lastClient);
    }

    private void report(String when, String side, int wrong, int looks, String had) {
        if (wrong > 0) {
            problems.add(when + ": the " + side + " had, in " + wrong + " of " + looks + " looks, " + had);
        }
    }

    /** Leaving the game now saves the player object as it is. */
    private void savedCorrectly(String when) {
        String saved = q.server(() -> QaCompat.save(q.player()));
        if (!saved.contains("points:" + POINTS) || !saved.contains("\"Boss\"")) {
            problems.add(when + ": leaving the game would lose the Prayer data");
        }
    }

    private static String presets() {
        PrayerData data = PrayerData.createDefault();
        data.setPreset(1, "Boss", ATTACK_MASK);
        data.setPreset(3, data.presetName(3), PROTECT_MASK);
        return data.presets().toString();
    }

    private static String describe(PrayerData data) {
        if (data == null) {
            return "unknown";
        }
        return "level " + data.level() + ", " + data.xp() + " XP, " + data.points() + " points, "
                + data.drainAccumulator() + " drained, " + (data.active() ? "active" : "inactive") + ", preset "
                + data.selectedPreset() + " of " + data.presets() + ", book " + data.bookEquipped();
    }
}
