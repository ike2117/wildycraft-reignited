package io.github.ike2117.wildycraft.qa;

import io.github.ike2117.wildycraft.world.LumbridgeSite;
import java.util.Objects;
import net.minecraft.client.CameraType;
import net.minecraft.core.Direction;
import net.minecraft.world.level.GameType;

/** What Lumbridge Castle and its ground look like in their land: from above, from across the river, along the bank and from the land. */
final class LumbridgeLookTests {
    private static final int VIEW = 10;

    private LumbridgeLookTests() {
    }

    static void look(QaContext q) {
        LumbridgeSite site = q.server(() -> Objects.requireNonNull(LumbridgeSite.find(GielinorMap.level(q))));
        q.note(site.toString());
        try (GielinorVisit visit = new GielinorVisit(q, VIEW)) {
            q.gameMode(GameType.SPECTATOR);
            q.view(CameraType.FIRST_PERSON, true);
            q.cmd("time set 5000");
            shoot(q, visit, "above", site, 1, 0, 75, 90, 0);
            shoot(q, visit, "across", site, 72, 0, 20, 16, 0);
            shoot(q, visit, "bank", site, 45, -55, 10, 14, -45);
            shoot(q, visit, "land", site, -80, 0, 22, 18, 180);
        } finally {
            q.cmd("time set 1000");
        }
    }

    /** From so many blocks towards the river and along it, looking away from the river, turned by an angle. */
    private static void shoot(QaContext q, GielinorVisit visit, String name, LumbridgeSite site, int out, int along, int above, float pitch, float turn) {
        Direction river = site.river();
        Direction side = river.getClockWise();
        visit.go(site.x() + river.getStepX() * out + side.getStepX() * along + 0.5, LumbridgeSite.SURFACE + above,
                site.z() + river.getStepZ() * out + side.getStepZ() * along + 0.5, river.getOpposite().toYRot() + turn, pitch);
        q.screenshot("look-lumbridge_" + name + ".png");
    }
}
