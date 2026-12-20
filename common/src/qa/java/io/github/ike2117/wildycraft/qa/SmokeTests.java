package io.github.ike2117.wildycraft.qa;

import dev.architectury.platform.Platform;
import io.github.ike2117.wildycraft.WildycraftMod;
import net.minecraft.core.Direction;

/** Checks that the mod loads and that the harness can drive the game. */
final class SmokeTests {
    private SmokeTests() {
    }

    static void world(QaContext q) {
        QaContext.check(Platform.isModLoaded(WildycraftMod.MOD_ID), "wildycraft is not loaded");
        q.input.hold("minecraft:stone");
        q.input.aim(0, QaSuite.FLOOR, 2, Direction.UP);
        q.input.use();
        QaContext.equal(q.block(0, QaSuite.FLOOR + 1, 2), "minecraft:stone", "placed block");
        q.screenshot("smoke-world.png");
        q.note("mod loaded, placed a block");
    }
}
