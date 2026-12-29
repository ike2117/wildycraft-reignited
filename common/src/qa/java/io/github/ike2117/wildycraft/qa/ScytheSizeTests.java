package io.github.ike2117.wildycraft.qa;

import io.github.ike2117.wildycraft.equipment.ScytheCombat;
import io.github.ike2117.wildycraft.equipment.ScytheSize;
import io.github.ike2117.wildycraft.equipment.ScytheSizing;
import io.github.ike2117.wildycraft.equipment.ScytheTargetOverrides;
import io.github.ike2117.wildycraft.equipment.ScytheTargetRules;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.level.ServerPlayer;
//? if >=26.1 {
import net.minecraft.server.permissions.PermissionSet;
//?}
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
//? if >=1.21 {
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
//?}
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.level.GameType;

/** How many hits of a scythe swing each kind of target takes, and the settings file and commands that change it. */
final class ScytheSizeTests {
    private static final String COMMAND = "wildycraft scythe ";
    private static final double X = 8.5;

    private ScytheSizeTests() {
    }

    static void sizes(QaContext q) {
        PrayerTests.setup(q, 99, 99);
        q.gameMode(GameType.SURVIVAL);
        Difficulty originalDifficulty = q.server(() -> q.level().getDifficulty());
        EquipmentTests.difficulty(q, Difficulty.NORMAL);
        double originalCrit = EquipmentTests.apothicCritBase(q, 0.0);
        try {
            q.server(() -> resetSettings(q));
            geometry();
            q.server(() -> {
                vanillaMobs(q);
                sizesAndAges(q);
                poses(q);
                scales(q);
                dragonByType(q);
                partsCount(q);
            });
            commands(q);
            q.server(() -> {
                overridesWin(q);
                QaContext.expectLog("scythe-settings", () -> settingsFile(q));
            });
        } finally {
            q.server(() -> resetSettings(q));
            EquipmentTests.apothicCritBase(q, originalCrit);
            q.discardMobs();
            EquipmentTests.difficulty(q, originalDifficulty);
        }
    }

    private static void resetSettings(QaContext q) throws IOException {
        Files.deleteIfExists(ScytheTargetOverrides.file());
        QaContext.check(ScytheTargetOverrides.of(q.level().getServer()).reload(), "no settings file should mean defaults");
    }

    private static void hits(LivingEntity target, int expected, String what) {
        QaContext.equal(ScytheCombat.hitsForTarget(target), expected, "hits on " + what);
    }

    /** Odd shapes no vanilla mob has. */
    private static void geometry() {
        shape(0.6F, 5.0F, ScytheSize.SMALL);
        shape(1.5F, 0.5F, ScytheSize.SMALL);
        shape(2.2F, 0.4F, ScytheSize.MEDIUM);
        shape(0.9F, 8.0F, ScytheSize.MEDIUM);
        shape(1.5F, 3.5F, ScytheSize.LARGE);
        // Four 1.5-block parts make a boss with a small body large; thin parts do not.
        parts(4 * 3.375F, 3.0F, ScytheSize.LARGE);
        parts(7.0F, 1.0F, ScytheSize.MEDIUM);
    }

    private static void shape(float width, float height, ScytheSize expected) {
        ScytheSizing.Shape shape = new ScytheSizing.Shape(width, height, width * width * height, width, 0);
        QaContext.equal(ScytheSizing.classifyGeometry(shape, ScytheTargetRules.Thresholds.DEFAULT), expected, "size of " + shape);
    }

    private static void parts(float volume, float effectiveWidth, ScytheSize expected) {
        ScytheSizing.Shape shape = new ScytheSizing.Shape(1.0F, 1.0F, volume, effectiveWidth, 4);
        QaContext.equal(ScytheSizing.classifyGeometry(shape, ScytheTargetRules.Thresholds.DEFAULT), expected, "size of " + shape);
    }

    private static void vanillaMobs(QaContext q) {
        Map<EntityType<? extends LivingEntity>, Integer> expected = Map.of(
                EntityType.HUSK, 1, EntityType.ENDERMAN, 1, EntityType.TURTLE, 1, EntityType.SPIDER, 2,
                EntityType.IRON_GOLEM, 2, EntityType.CAMEL, 3, EntityType.SNIFFER, 3, EntityType.RAVAGER, 3,
                EntityType.WARDEN, 3, EntityType.WITHER, 3);
        expected.forEach((type, hits) -> {
            LivingEntity mob = EquipmentTests.spawn(q, type, X, X);
            hits(mob, hits, type.toString());
            mob.discard();
        });
        LivingEntity warden = EquipmentTests.spawn(q, EntityType.WARDEN, X, X);
        QaContext.equal(ScytheSizing.inspect(warden).reason(), ScytheSizing.Reason.TAG_LARGE, "why a Warden is large");
        warden.discard();
    }

    private static void sizesAndAges(QaContext q) {
        int[] slimeHits = {1, 1, 2, 3};
        for (int size = 1; size <= slimeHits.length; size++) {
            Slime slime = EquipmentTests.spawn(q, EntityType.SLIME, X, X);
            slime.setSize(size, true);
            hits(slime, slimeHits[size - 1], "a Slime of size " + size);
            slime.discard();
        }
        baby(q, EntityType.HORSE);
        baby(q, EntityType.CAMEL);
        baby(q, EntityType.SNIFFER);
    }

    private static void baby(QaContext q, EntityType<? extends AgeableMob> type) {
        AgeableMob mob = EquipmentTests.spawn(q, type, X, X);
        mob.setBaby(true);
        hits(mob, 1, "a baby " + type);
        mob.discard();
    }

    /** A pose changes the hitbox, but not the size. */
    private static void poses(QaContext q) {
        posed(q, EntityType.CAMEL, Pose.SITTING);
        posed(q, EntityType.RAVAGER, Pose.SLEEPING);
        ServerPlayer player = q.player();
        Pose before = player.getPose();
        try {
            for (Pose pose : new Pose[] {Pose.STANDING, Pose.CROUCHING, Pose.SWIMMING}) {
                player.setPose(pose);
                hits(player, 1, "a player in pose " + pose);
            }
        } finally {
            player.setPose(before);
        }
    }

    private static void posed(QaContext q, EntityType<? extends LivingEntity> type, Pose pose) {
        LivingEntity mob = EquipmentTests.spawn(q, type, X, X);
        float standing = mob.getBbHeight();
        mob.setPose(pose);
        mob.refreshDimensions();
        QaContext.check(mob.getBbHeight() < standing, type + " should be lower in pose " + pose);
        hits(mob, 3, type + " in pose " + pose);
        mob.discard();
    }

    /** The scale attribute came with 1.20.5. */
    private static void scales(QaContext q) {
        //? if >=1.21 {
        scaled(q, EntityType.HUSK, 1.5, Pose.STANDING, 2);
        scaled(q, EntityType.HUSK, 2.2, Pose.STANDING, 3);
        scaled(q, EntityType.HUSK, 2.5, Pose.CROUCHING, 3);
        scaled(q, EntityType.HUSK, 2.5, Pose.SWIMMING, 3);
        scaled(q, EntityType.RAVAGER, 0.5, Pose.STANDING, 1);
        //?}
    }

    //? if >=1.21 {
    private static void scaled(QaContext q, EntityType<? extends LivingEntity> type, double scale, Pose pose, int expected) {
        LivingEntity mob = EquipmentTests.spawn(q, type, X, X);
        AttributeInstance attribute = mob.getAttribute(Attributes.SCALE);
        QaContext.check(attribute != null, type + " has no scale");
        attribute.setBaseValue(scale);
        mob.setPose(pose);
        mob.refreshDimensions();
        hits(mob, expected, type + " at scale " + scale + " in pose " + pose);
        mob.discard();
    }
    //?}

    /** The Ender Dragon is in no Wildycraft tag, so this shows that the loader's own boss tag is found. */
    private static void dragonByType(QaContext q) {
        LivingEntity dragon = EquipmentTests.spawn(q, EntityType.ENDER_DRAGON, X, X);
        ScytheSizing.Classification found = ScytheSizing.inspect(dragon);
        QaContext.equal(found.size(), ScytheSize.LARGE, "the size of an Ender Dragon");
        QaContext.equal(found.reason(), ScytheSizing.Reason.BOSS_TAG, "why an Ender Dragon is large");
        QaContext.equal(found.shape().parts(), 8, "parts of an Ender Dragon");
        dragon.discard();
    }

    /** A mob with a small body of its own is as big as its parts. */
    private static void partsCount(QaContext q) {
        LivingEntity[] parts = new LivingEntity[3];
        for (int i = 0; i < parts.length; i++) {
            parts[i] = EquipmentTests.spawn(q, EntityType.IRON_GOLEM, X, X);
        }
        ScytheSizing.Shape body = new ScytheSizing.Shape(0.5F, 0.5F, 0.125F, 0.5F, 0);
        ScytheSizing.Shape whole = ScytheSizing.withParts(body, new Entity[] {parts[0], null, parts[1], parts[2]});
        QaContext.equal(whole.parts(), 3, "parts counted");
        QaContext.near(whole.volume(), 3 * 1.4 * 1.4 * 2.7, 0.01, "volume of the parts");
        QaContext.near(whole.effectiveWidth(), 1.4 * Math.sqrt(3), 0.01, "effective width of the parts");
        ScytheTargetRules.Thresholds limits = ScytheTargetRules.Thresholds.DEFAULT;
        QaContext.equal(ScytheSizing.classifyGeometry(body, limits), ScytheSize.SMALL, "size of the body alone");
        QaContext.equal(ScytheSizing.classifyGeometry(whole, limits), ScytheSize.LARGE, "size with the parts");
        EquipmentTests.discard(parts);
    }

    // ---- Commands and the settings file ----

    /** The settings file beats Wildycraft's tag and the boss tags. */
    private static void overridesWin(QaContext q) {
        LivingEntity wither = EquipmentTests.spawn(q, EntityType.WITHER, X, X);
        LivingEntity warden = EquipmentTests.spawn(q, EntityType.WARDEN, X, X);
        LivingEntity dragon = EquipmentTests.spawn(q, EntityType.ENDER_DRAGON, X, X);
        q.cmd(COMMAND + "set minecraft:wither small", COMMAND + "set minecraft:warden medium",
                COMMAND + "set minecraft:ender_dragon small");
        hits(wither, 1, "a Wither set to small");
        hits(warden, 2, "a Warden set to medium");
        hits(dragon, 1, "an Ender Dragon set to small");
        q.cmd(COMMAND + "clear minecraft:wither", COMMAND + "clear minecraft:warden", COMMAND + "clear minecraft:ender_dragon");
        hits(wither, 3, "a Wither after clear");
        hits(warden, 3, "a Warden after clear");
        hits(dragon, 3, "an Ender Dragon after clear");
        EquipmentTests.discard(wither, warden, dragon);
    }

    private static void commands(QaContext q) {
        q.input.hold(EquipmentTests.SCYTHE);
        q.server(() -> {
            LivingEntity turtle = EquipmentTests.spawn(q, EntityType.TURTLE, X, X);
            q.cmd(COMMAND + "inspect " + turtle.getStringUUID(), COMMAND + "inspect @s",
                    COMMAND + "inspect type minecraft:turtle", COMMAND + "list");
            turtle.discard();
            operatorsOnly(q);
            fails(q, COMMAND + "inspect type minecraft:arrow");
            fails(q, COMMAND + "set minecraft:arrow large");
            fails(q, COMMAND + "clear minecraft:husk");
            q.cmd(COMMAND + "set minecraft:husk large", COMMAND + "list");
            QaContext.check(Files.exists(ScytheTargetOverrides.file()), "set should save " + ScytheTargetOverrides.file());
        });
        EquipmentTests.charged(q, () -> {
            LivingEntity husk = EquipmentTests.spawn(q, EntityType.HUSK, 0.5, 2.5);
            hits(husk, 3, "a Husk set to large");
            EquipmentTests.hit(q, husk);
            EquipmentTests.lost(husk, 70.0, "damage to a Husk set to large");
            QaContext.check(ScytheTargetOverrides.of(q.level().getServer()).reload(), "the saved file should load");
            hits(husk, 3, "a Husk set to large, after a reload");
            q.cmd(COMMAND + "clear minecraft:husk");
            hits(husk, 1, "a Husk after clear");
            husk.discard();
        });
    }

    /** Everyone may ask, only operators may change anything. */
    private static void operatorsOnly(QaContext q) {
        //? if >=26.1 {
        CommandSourceStack source = q.player().createCommandSourceStack().withPermission(PermissionSet.NO_PERMISSIONS);
        //?} else {
        /*CommandSourceStack source = q.player().createCommandSourceStack().withPermission(0);
        *///?}
        var dispatcher = q.level().getServer().getCommands().getDispatcher();
        for (String name : new String[] {"inspect", "set", "clear", "list", "reload"}) {
            var command = dispatcher.findNode(List.of("wildycraft", "scythe", name));
            QaContext.check(command != null, "no command /" + COMMAND + name);
            QaContext.equal(command.canUse(source), name.equals("inspect"), "a player without rights may use " + name);
        }
    }

    private static void fails(QaContext q, String command) {
        boolean failed = false;
        try {
            q.cmd(command);
        } catch (QaContext.QaFailure expected) {
            failed = true;
        }
        QaContext.check(failed, "/" + command + " should fail");
    }

    /** Hand-written files: other mods' ids survive, bad values fall back, and a broken file is neither used nor lost. */
    private static void settingsFile(QaContext q) throws IOException {
        Path file = ScytheTargetOverrides.file();
        ScytheTargetOverrides settings = ScytheTargetOverrides.of(q.level().getServer());
        Files.writeString(file, "{\"includeConventionBosses\": false, \"thresholds\": {\"mediumVolume\": -1, \"largeVolume\": 5.0},"
                + " \"overrides\": {\"absentmod:hydra\": \"large\", \"pig\": \"medium\", \"minecraft:cow\": \"huge\","
                + " \"\": \"large\", \"minecraft:\": \"large\"}}");
        q.cmd(COMMAND + "reload");
        ScytheTargetRules rules = settings.rules();
        QaContext.equal(rules.listed(), Map.of("absentmod:hydra", ScytheSize.LARGE, "minecraft:pig", ScytheSize.MEDIUM), "overrides");
        QaContext.equal(rules.thresholds(), new ScytheTargetRules.Thresholds(1.75F, 0.8F, 5.0F, 1.2F), "limits");
        QaContext.check(!rules.bossesLarge(), "the boss tags should be off");
        LivingEntity dragon = EquipmentTests.spawn(q, EntityType.ENDER_DRAGON, X, X);
        QaContext.equal(ScytheSizing.inspect(dragon).reason(), ScytheSizing.Reason.GEOMETRY, "what decides without boss tags");
        dragon.discard();
        LivingEntity golem = EquipmentTests.spawn(q, EntityType.IRON_GOLEM, X, X);
        hits(golem, 3, "an Iron Golem with a lower limit");
        q.cmd(COMMAND + "set minecraft:pig small", COMMAND + "clear minecraft:pig");
        QaContext.check(Files.readString(file).contains("absentmod:hydra"), "saving should keep the ids of absent mods");
        QaContext.equal(settings.rules().listed(), Map.of("absentmod:hydra", ScytheSize.LARGE), "overrides after clear");

        settingsScreen(file);

        String broken = "{\"overrides\": ";
        Files.writeString(file, broken);
        fails(q, COMMAND + "reload");
        fails(q, COMMAND + "set minecraft:pig large");
        QaContext.equal(Files.readString(file), broken, "the broken file");
        hits(golem, 3, "an Iron Golem while the file is broken");
        golem.discard();
        q.note("settings file: absent mods kept, bad values skipped, broken file left alone");
    }

    /** What the config screens save: everything but the overrides, and nothing over a file with errors in it. */
    private static void settingsScreen(Path file) throws IOException {
        List<String> problems = new ArrayList<>();
        ScytheTargetRules.Thresholds updated = new ScytheTargetRules.Thresholds(2.0F, 0.9F, 7.0F, 1.4F);
        Files.writeString(file, "{\"includeConventionBosses\": false, \"overrides\": {\"absentmod:hydra\": \"large\"}}");
        QaContext.check(ScytheTargetOverrides.saveRules(file, true, updated, problems::add), "saveRules should save valid thresholds");
        ScytheTargetRules reloaded = ScytheTargetOverrides.readFromDisk(file, problems::add);
        QaContext.equal(problems, List.of(), "problems with a good file");
        QaContext.check(reloaded.bossesLarge(), "saveRules should update bossesLarge");
        QaContext.equal(reloaded.thresholds(), updated, "saveRules should update thresholds");
        QaContext.equal(reloaded.listed(), Map.of("absentmod:hydra", ScytheSize.LARGE), "saveRules should keep overrides");

        // Readable, but with a setting that saving would wipe out.
        String wrong = "{\"thresholds\": {\"mediumVolume\": \"2\"}}";
        Files.writeString(file, wrong);
        ScytheTargetOverrides.readFromDisk(file, problems::add);
        QaContext.equal(problems.size(), 1, "problems with a limit that is no number: " + problems);
        QaContext.check(!ScytheTargetOverrides.saveRules(file, false, updated, problems::add),
                "saveRules must refuse files with bad settings");
        QaContext.equal(Files.readString(file), wrong, "the file with a bad limit");

        String broken = "{\"overrides\": ";
        Files.writeString(file, broken);
        QaContext.check(!ScytheTargetOverrides.saveRules(file, false, updated, problems::add), "saveRules must refuse corrupt files");
        QaContext.equal(Files.readString(file), broken, "the broken file after saveRules");
    }
}
