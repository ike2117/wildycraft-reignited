package io.github.ike2117.wildycraft.qa;

import io.github.ike2117.wildycraft.world.GielinorWorld;
import io.github.ike2117.wildycraft.world.LumbridgeBridgePlan;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.CameraType;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The bridge and the dock beside Lumbridge Castle in finished chunks: delegates structural checks to
 * {@link LumbridgeBridgeServer}, verifies entity persistence and breaking across world reloads, and takes pictures when enabled.
 */
final class LumbridgeBridgeTests {
    private static final int VIEW = 10;
    private static final int MID = LumbridgeBridge.MID;
    private static final int WATER = LumbridgeBridge.WATER;
    private static final int BOARDS = LumbridgeBridge.BOARDS;
    /** Rivers of 56 to 59 blocks to the north, of 21 to the south, of 28 to the east, and one to the west that is too wide. */
    static final long USUAL = 2;
    static final long NARROW = 4;
    static final long SHORT = 5;
    static final long WIDE = 3;
    private static final int HITS = 60;

    private LumbridgeBridgeTests() {
    }

    // ---- The tests ----

    /** The usual test world has a wide river. */
    static void dock(QaContext q) {
        LumbridgeBridge dock = LumbridgeBridgeServer.dockChecked(q);
        if (!q.pictures()) {
            return;
        }
        try (GielinorVisit visit = new GielinorVisit(q, VIEW)) {
            prepare(q);
            dockPictures(q, visit, dock, "lumbridge_dock-", true);
        }
    }

    /** Another world has a river that a whole bridge fits over. */
    static void bridge(QaContext q) {
        LumbridgeBridge bridge = LumbridgeBridgeServer.checked(q, 4, 88);
        if (!q.pictures()) {
            return;
        }
        try (GielinorVisit visit = new GielinorVisit(q, VIEW)) {
            prepare(q);
            bridgePictures(q, visit, bridge, "lumbridge_bridge-");
        }
    }

    /** Only for the pictures: the same bridge from everywhere else. */
    static void lookAtBridge(QaContext q) {
        LumbridgeBridge bridge = q.server(() -> LumbridgeBridge.find(GielinorMap.level(q)));
        try (GielinorVisit visit = new GielinorVisit(q, VIEW)) {
            prepare(q);
            morePictures(q, visit, bridge, "look-lumbridge_bridge_");
        }
    }

    /** The same bridge is still there after its world was closed, nothing is there twice, and all that lies about can be taken. */
    static void stays(QaContext q) {
        LumbridgeBridge bridge = q.server(() -> LumbridgeBridge.find(GielinorMap.level(q)));
        int middle = (bridge.plan().near() + bridge.plan().far()) / 2;
        Map<String, Integer> before;
        try (GielinorChunks land = GielinorChunks.finished(q, LumbridgeBridgeServer.spot(bridge, middle), 88)) {
            LumbridgeBridgeServer.untilLoaded(q, bridge);
            before = q.server(() -> LumbridgeBridgeServer.entities(GielinorMap.level(q), bridge));
        }
        QaSuite.reopenWorld(q);
        LumbridgeBridge again = q.server(() -> LumbridgeBridge.find(GielinorMap.level(q)));
        QaContext.equal(again.plan(), bridge.plan(), "the bridge after the world was opened again");
        try (GielinorChunks land = GielinorChunks.finished(q, LumbridgeBridgeServer.spot(again, middle), 88)) {
            LumbridgeBridgeServer.untilLoaded(q, again);
            QaContext.equal(q.server(() -> LumbridgeBridgeServer.entities(GielinorMap.level(q), again)), before,
                    "fish and boats after the world was opened again");
            enterWithoutRendering(q, again.point(new Vec3(again.plan().near() + 18, 20, MID)));
            try {
                q.server(() -> canBeTaken(q, GielinorMap.level(q), again));
            } finally {
                GielinorVisit.leave(q);
            }
        }
    }

    /** Moves the player into Gielinor without waiting for client terrain rendering. */
    static void enterWithoutRendering(QaContext q, Vec3 at) {
        q.gameMode(GameType.SPECTATOR);
        q.cmd(String.format(Locale.ROOT, "execute in %s run tp @s %.2f %.2f %.2f 0 0", "wildycraft:gielinor", at.x, at.y, at.z));
        q.waitClient("Gielinor on the client", 400, () -> q.mc.screen == null && q.mc.level != null && q.mc.player != null
                && q.mc.level.dimension() == GielinorWorld.GIELINOR);
    }

    /** One of the shortest, in a world with the river to the south. */
    static void shortBridge(QaContext q) {
        shortBridge(q, Direction.SOUTH);
    }

    /** A little longer, so that it has a landing, and with the river to the east. */
    static void eastBridge(QaContext q) {
        shortBridge(q, Direction.EAST);
    }

    private static void shortBridge(QaContext q, Direction river) {
        LumbridgeBridge bridge = LumbridgeBridgeServer.checked(q, 2, 72);
        LumbridgeBridgePlan plan = bridge.plan();
        QaContext.equal(plan.river(), river, "where the river is");
        if (!q.pictures()) {
            return;
        }
        String name = "lumbridge_bridge_" + river.getName() + "-";
        try (GielinorVisit visit = new GielinorVisit(q, VIEW)) {
            prepare(q);
            shot(q, visit, bridge, name + "river", new Vec3(plan.near() + 16, 6.5, MID + 28), new Vec3(plan.near() + 8, 1, MID));
            shot(q, visit, bridge, name + "waterline", new Vec3(plan.near() + 15, WATER + 2.2, MID + 13), new Vec3(plan.near() + 7, 0, MID));
            shot(q, visit, bridge, name + "far_bank", new Vec3(plan.far() + 28, 9, MID + 16), new Vec3(plan.near() + 8, 0, MID - 4));
        }
    }

    /** Only for the pictures: a dock with the river to the west. */
    static void otherDock(QaContext q) {
        LumbridgeBridge dock = q.server(() -> LumbridgeBridge.find(GielinorMap.level(q)));
        q.note(dock.plan().toString());
        try (GielinorVisit visit = new GielinorVisit(q, VIEW)) {
            prepare(q);
            dockPictures(q, visit, dock, "look-lumbridge_dock_west_", true);
        }
    }

    /** With bare hands: each gives itself, and the fish as well. */
    private static void canBeTaken(QaContext q, ServerLevel level, LumbridgeBridge bridge) {
        ServerPlayer player = q.player();
        player.setGameMode(GameType.SURVIVAL);
        List<String> drops = new ArrayList<>();
        for (Entity each : LumbridgeBridgeServer.all(level, bridge)) {
            AABB around = each.getBoundingBox().inflate(2);
            for (int i = 0; i < HITS && !each.isRemoved(); i++) {
                player.attack(each);
            }
            QaContext.check(each.isRemoved(), each + " is still there");
            for (ItemEntity drop : level.getEntitiesOfClass(ItemEntity.class, around)) {
                drops.add(QaContext.id(drop.getItem()));
                drop.discard();
            }
        }
        player.setGameMode(GameType.SPECTATOR);
        QaContext.equal(drops.stream().sorted().toList(), List.of("minecraft:cod", "minecraft:dark_oak_boat", "minecraft:item_frame", "minecraft:spruce_boat"), "what they give");
    }

    // ---- Pictures ----

    private static void prepare(QaContext q) {
        q.gameMode(GameType.SPECTATOR);
        q.view(CameraType.FIRST_PERSON, true);
        q.cmd("time set 4000");
    }

    private static void bridgePictures(QaContext q, GielinorVisit visit, LumbridgeBridge bridge, String name) {
        LumbridgeBridgePlan plan = bridge.plan();
        int n = plan.near();
        int f = plan.far();
        int c = n + (f - n) / 2;
        shot(q, visit, bridge, name + "river", new Vec3(n + 0.62 * (f - n), 8.5, MID + 34), new Vec3(n + 0.36 * (f - n), 1.5, 18));
        shot(q, visit, bridge, name + "house", new Vec3(c - 8.5, 6.6, MID + 10.5), new Vec3(c + 0.5, 4.9, MID + 0.5));
    }

    private static void morePictures(QaContext q, GielinorVisit visit, LumbridgeBridge bridge, String name) {
        LumbridgeBridgePlan plan = bridge.plan();
        int n = plan.near();
        int f = plan.far();
        int c = n + (f - n) / 2;
        int p = n + plan.span() + 1;
        shot(q, visit, bridge, name + "approach", new Vec3(n - 17, 3.4, MID + 3.4), new Vec3(n + 12, 1.9, MID - 0.6));
        shot(q, visit, bridge, name + "gate", new Vec3(-36, 9, 31), new Vec3(4, 1, 21));
        shot(q, visit, bridge, name + "across", new Vec3(n + 7.5, 3.12, MID - 1.3), new Vec3(n + 17.5, 2.8, MID + 1.7));
        shot(q, visit, bridge, name + "inside", new Vec3(c + 3.2, 4.75, MID + 2.2), new Vec3(c - 3.2, 4.5, MID - 4.5));
        shot(q, visit, bridge, name + "fishing", new Vec3(p + 2.6, 4.2, MID + 1.2), new Vec3(p + 0.6, 2.2, MID + 6.4));
        shot(q, visit, bridge, name + "fishing_side", new Vec3(p - 7.6, 0.4, MID + 12.2), new Vec3(p + 0.4, 0.3, MID + 6));
        shot(q, visit, bridge, name + "landing", new Vec3(n + 11, 0.5, MID + 22), new Vec3(n - 1, -3.4, MID + 7));
        shot(q, visit, bridge, name + "waterline", new Vec3(c + 17, WATER + 2.2, MID + 17), new Vec3(c - 4, 1.2, MID));
        shot(q, visit, bridge, name + "castle_side", new Vec3(c + 12, WATER + 5, MID - 20), new Vec3(c - 2, 1.5, MID));
        shot(q, visit, bridge, name + "far_bank", new Vec3(f + 30, 11, MID + 18), new Vec3(f - 4, 0, MID - 1));
        shot(q, visit, bridge, name + "above", new Vec3(c + 6, 62, MID + 0.5), new Vec3(c + 6.5, 0, MID));
    }

    private static void dockPictures(QaContext q, GielinorVisit visit, LumbridgeBridge dock, String name, boolean isAll) {
        int n = dock.plan().near();
        int e = dock.plan().far();
        double y = BOARDS + 1;
        shot(q, visit, dock, name + "river", new Vec3(n + 38, 5.5, MID + 27), new Vec3(n + 9, 0.5, MID - 5));
        if (!isAll) {
            return;
        }
        shot(q, visit, dock, name + "approach", new Vec3(n - 6.2, 2.62, MID + 0.9), new Vec3(n + 12, -5.2, MID + 0.7));
        shot(q, visit, dock, name + "quay", new Vec3(n + 17, 0.8, MID + 14), new Vec3(n + 2, -3.6, MID - 1));
        shot(q, visit, dock, name + "stall", new Vec3(n + 3.7, y + 2.6, MID + 2.4), new Vec3(n + 3.5, y + 1.6, MID + 5.5));
        shot(q, visit, dock, name + "fishing", new Vec3(e - 0.6, y + 2.6, MID - 1.6), new Vec3(e - 3.4, y + 0.6, MID - 4.6));
        shot(q, visit, dock, name + "end", new Vec3(e + 10, WATER + 2.2, MID - 9), new Vec3(e - 3, y + 1.5, MID));
        shot(q, visit, dock, name + "waterline", new Vec3(n + 21.5, WATER + 1.8, MID + 17), new Vec3(n + 9, y, MID + 3));
        shot(q, visit, dock, name + "castle_side", new Vec3(n + 22, -1, MID - 18), new Vec3(n + 6, y + 1, MID - 4));
        shot(q, visit, dock, name + "above", new Vec3(n + 8, 46, MID + 0.5), new Vec3(n + 8.5, 0, MID));
    }

    private static void shot(QaContext q, GielinorVisit visit, LumbridgeBridge bridge, String name, Vec3 eye, Vec3 target) {
        look(visit, bridge, eye, target);
        q.ticks(20);
        q.screenshot(name + ".png");
    }

    /** Looks from the eyes of someone at one point to another. */
    private static void look(GielinorVisit visit, LumbridgeBridge bridge, Vec3 eye, Vec3 target) {
        Vec3 from = bridge.point(eye);
        Vec3 way = bridge.point(target).subtract(from);
        double yaw = Math.toDegrees(Math.atan2(-way.x, way.z));
        double pitch = -Math.toDegrees(Math.atan2(way.y, Math.hypot(way.x, way.z)));
        visit.go(from.x, from.y - 1.62, from.z, (float) yaw, (float) pitch);
    }
}
