package io.github.ike2117.wildycraft.qa;

import io.github.ike2117.wildycraft.prayer.PrayerAltarBlock;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;
import net.minecraft.client.CameraType;
import net.minecraft.core.BlockPos;
import net.minecraft.server.packs.repository.PackRepository;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;

/** Prototype only: photographs one outfit of the Monk, from the resource pack that generate.py wrote for it. */
final class MonkOutfitPreview {
    private static final String MONK = "wildycraft:monk";
    private static final String CLERIC = "minecraft:cleric";
    private static final int GROUND = QaSuite.FLOOR + 1;
    private static final double EYE = 1.62;
    private static final double STAGE = 6.5;
    private static final float FRONT = 180;
    private static final int CHURCH = 200;

    private MonkOutfitPreview() {
    }

    static void shoot(QaContext q, String option) throws IOException {
        List<String> selected = q.client(() -> List.copyOf(q.mc.getResourcePackRepository().getSelectedIds()));
        Difficulty original = q.server(() -> q.level().getDifficulty());
        int width = q.client(() -> q.mc.getWindow().getScreenWidth());
        int height = q.client(() -> q.mc.getWindow().getScreenHeight());
        int fov = q.client(() -> q.mc.options.fov().get());
        EquipmentTests.difficulty(q, Difficulty.NORMAL);
        try {
            wear(q, option);
            resize(q, 1920, 1080);
            q.gameMode(GameType.SPECTATOR);
            q.view(CameraType.FIRST_PERSON, true);
            // The sun is behind the camera, and the zombies are in the shade of a beam that no picture shows.
            q.cmd("time set 4000", "fill -12 " + (GROUND + 9) + " 6 12 " + (GROUND + 9) + " 6 minecraft:stone",
                    "fill -14 " + GROUND + " 13 14 " + (GROUND + 7) + " 13 minecraft:light_gray_concrete");
            lineup(q, option);
            others(q, option);
            church(q, option);
        } finally {
            q.client(() -> q.mc.options.fov().set(fov));
            q.resetView();
            q.discardMobs();
            resize(q, width, height);
            q.gameMode(GameType.CREATIVE);
            EquipmentTests.difficulty(q, original);
            q.client(() -> q.mc.getResourcePackRepository().setSelected(selected));
        }
    }

    private static void wear(QaContext q, String option) throws IOException {
        Path from = Path.of(System.getenv("MONK_OUTFITS"), option);
        String name = "monk_" + option;
        Path to = q.client(() -> q.mc.getResourcePackDirectory()).resolve(name);
        try (Stream<Path> files = Files.walk(from)) {
            for (Path file : files.filter(Files::isRegularFile).toList()) {
                Path copy = to.resolve(from.relativize(file).toString());
                Files.createDirectories(copy.getParent());
                Files.copy(file, copy);
            }
        }
        q.client(() -> {
            PackRepository packs = q.mc.getResourcePackRepository();
            packs.reload();
            List<String> all = new ArrayList<>(packs.getSelectedIds());
            all.removeIf(id -> id.startsWith("file/monk_"));
            all.add("file/" + name);
            packs.setSelected(all);
            QaContext.check(packs.getSelectedIds().contains("file/" + name), "the pack " + name + " is not in use");
        });
        CompletableFuture<Void> loaded = q.client(() -> q.mc.reloadResourcePacks());
        q.waitForResources(() -> loaded.isDone() && q.mc.getOverlay() == null);
    }

    private static void lineup(QaContext q, String option) {
        double[] at = {2.4, 1.2, 0, -1.2, -2.4};
        place(q, "villager", CLERIC, "plains", at[0], 205);
        place(q, "villager", MONK, "plains", at[1], FRONT);
        place(q, "villager", MONK, "plains", at[2], 220);
        place(q, "villager", MONK, "plains", at[3], 270);
        place(q, "villager", MONK, "plains", at[4], 0);
        aim(q, new double[]{0, 1.6, 0.6}, new double[]{0, 1.03, STAGE}, 30);
        q.screenshot("monk-" + option + "-lineup.png");
        aim(q, new double[]{0, 1.9, 2.9}, new double[]{0, 1.45, STAGE}, 30);
        q.screenshot("monk-" + option + "-close.png");
        aim(q, new double[]{-1.8, 1.9, 2.9}, new double[]{-1.8, 1.45, STAGE}, 30);
        q.screenshot("monk-" + option + "-back.png");
        q.discardMobs();
    }

    private static void others(QaContext q, String option) {
        double[] at = {2.4, 1.2, 0, -1.2, -2.4};
        place(q, "zombie_villager", CLERIC, "plains", at[0], 205);
        place(q, "zombie_villager", MONK, "plains", at[1], FRONT);
        place(q, "zombie_villager", MONK, "plains", at[2], 220);
        place(q, "zombie_villager", MONK, "plains", at[3], 270);
        place(q, "zombie_villager", MONK, "plains", at[4], 0);
        aim(q, new double[]{0, 1.6, 0.6}, new double[]{0, 1.03, STAGE}, 30);
        q.screenshot("monk-" + option + "-zombie.png");
        q.discardMobs();
        place(q, "villager", CLERIC, "desert", at[0], 205);
        place(q, "villager", MONK, "desert", at[1], 205);
        place(q, "villager", MONK, "snow", at[2], FRONT);
        place(q, "villager", MONK, "swamp", at[3], 155);
        place(q, "villager", MONK, "savanna", at[4], 155);
        aim(q, new double[]{0, 1.6, 0.6}, new double[]{0, 1.03, STAGE}, 30);
        q.screenshot("monk-" + option + "-biomes.png");
        q.discardMobs();
    }

    /** The church of a village, from its structure file and not in Gielinor, with a Monk at the altar. */
    private static void church(QaContext q, String option) {
        q.cmd("tp @s " + CHURCH + " " + (GROUND + 12) + " " + CHURCH + " 0 0");
        q.waitClient("the land", 200, () -> q.mc.level.hasChunkAt(new BlockPos(CHURCH, GROUND, CHURCH + 40)));
        q.ticks(20);
        BlockPos altar = q.server(() -> altar(q));
        if (altar == null) {
            q.cmd("place template wildycraft:misthalin_village/houses/church " + CHURCH + " " + GROUND + " " + CHURCH);
            altar = q.server(() -> altar(q));
        }
        QaContext.check(altar != null, "no altar in the church");
        double x = altar.getX() + 0.5;
        double y = altar.getY() - GROUND;
        double z = altar.getZ() + 0.5;
        // The church may have a villager of its own.
        emptyChurch(q);
        summon(q, "villager", MONK, "plains", x + 1.25, y, z + 1.5, 35);
        aim(q, new double[]{x - 0.6, y + 1.7, z + 6}, new double[]{x + 0.5, y + 1.05, z + 0.8}, 32);
        q.ticks(20);
        q.screenshot("monk-" + option + "-church.png");
        emptyChurch(q);
    }

    private static void emptyChurch(QaContext q) {
        AABB box = new AABB(CHURCH, GROUND - 2, CHURCH, CHURCH + 41, GROUND + 30, CHURCH + 41);
        q.server(() -> q.level().getEntities((Entity) null, box, each -> !(each instanceof Player)).stream()
                .filter(each -> each instanceof Mob).forEach(Entity::discard));
        q.ticks(2);
    }

    private static BlockPos altar(QaContext q) {
        for (BlockPos pos : BlockPos.betweenClosed(CHURCH, GROUND, CHURCH, CHURCH + 40, GROUND + 6, CHURCH + 40)) {
            if (q.level().getBlockState(pos).getBlock() instanceof PrayerAltarBlock) {
                return pos.immutable();
            }
        }
        return null;
    }

    private static void place(QaContext q, String kind, String profession, String biome, double x, float yaw) {
        summon(q, kind, profession, biome, x, 0, STAGE, yaw);
    }

    private static void summon(QaContext q, String kind, String profession, String biome, double x, double up, double z, float yaw) {
        q.cmd(String.format(Locale.ROOT, "summon minecraft:%s %.2f %.2f %.2f {NoAI:1b,Silent:1b,PersistenceRequired:1b,Rotation:[%.1ff,0f],"
                + "VillagerData:{profession:\"%s\",level:5,type:\"minecraft:%s\"}}", kind, x, GROUND + up, z, yaw, profession, biome));
    }

    /** Heights are from the ground, and the first point is where the eye is. */
    private static void aim(QaContext q, double[] eye, double[] target, int fov) {
        double x = target[0] - eye[0];
        double y = target[1] - eye[1];
        double z = target[2] - eye[2];
        double yaw = Math.toDegrees(Math.atan2(-x, z));
        double pitch = -Math.toDegrees(Math.atan2(y, Math.hypot(x, z)));
        q.client(() -> q.mc.options.fov().set(fov));
        q.cmd(String.format(Locale.ROOT, "tp @s %.3f %.3f %.3f %.2f %.2f", eye[0], GROUND + eye[1] - EYE, eye[2], yaw, pitch));
        q.ticks(10);
    }

    private static void resize(QaContext q, int width, int height) {
        q.client(() -> q.mc.getWindow().setWindowed(width, height));
        q.waitClient("a window of " + width + "x" + height, 6000,
                () -> q.mc.getMainRenderTarget().width == width && q.mc.getMainRenderTarget().height == height);
        q.ticks(2);
    }
}
