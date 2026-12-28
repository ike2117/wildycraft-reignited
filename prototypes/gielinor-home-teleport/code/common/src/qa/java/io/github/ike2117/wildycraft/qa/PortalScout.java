package io.github.ike2117.wildycraft.qa;

import java.util.Locale;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;

/** THROWAWAY. Looks at the places that the clips are recorded in. */
final class PortalScout {
    private PortalScout() {
    }

    static void run(QaContext q) {
        q.client(() -> q.mc.options.chunkSectionFadeInTime().set(0.0));
        q.cmd("time set 5000", "gamemode spectator");
        q.view(CameraType.FIRST_PERSON, true);
        GielinorVisit.see(q, 8);
        for (int yaw = 0; yaw < 360; yaw += 45) {
            look(q, false, PortalSpots.LAKE, yaw, "lake");
            look(q, false, PortalSpots.PATH, yaw, "path");
            look(q, false, PortalSpots.CHALK, yaw, "chalk");
            look(q, true, PortalSpots.RIVER, yaw, "river");
            look(q, true, PortalSpots.MEADOW, yaw, "meadow");
        }
    }

    private static void look(QaContext q, boolean gielinor, Vec3 at, int yaw, String name) {
        Vec3 eye = at.subtract(Vec3.directionFromRotation(0, yaw).scale(9)).add(0, 2.4, 0);
        go(q, gielinor, eye, yaw, 18, 6);
        q.captureFrame(name + String.format("%03d", yaw) + ".png", 3);
    }

    /** Goes there and waits until it is all drawn. */
    static void go(QaContext q, boolean gielinor, Vec3 at, double yaw, double pitch, int radius) {
        q.unseen(() -> {
            q.cmd(String.format(Locale.ROOT, "execute in %s run tp @s %.2f %.2f %.2f %.1f %.1f", gielinor ? "wildycraft:gielinor" : "minecraft:overworld", at.x, at.y, at.z, yaw, pitch));
            q.ticks(20);
            for (int k = 0; k < 4; k++) {
                q.waitClient("land", 20_000, () -> q.mc.screen == null && q.mc.level != null && around(q.mc, radius) && QaCompat.allSectionsRendered(q.mc));
                q.ticks(8);
            }
        });
    }

    private static boolean around(Minecraft mc, int r) {
        int side = 2 * r + 1;
        for (int k = 0; k < side * side; k++) {
            int dx = k % side - r;
            int dz = k / side - r;
            if (dx * dx + dz * dz < r * r && !mc.level.getChunkSource().hasChunk((mc.player.getBlockX() >> 4) + dx, (mc.player.getBlockZ() >> 4) + dz)) {
                return false;
            }
        }
        return true;
    }
}
