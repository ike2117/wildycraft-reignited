package io.github.ike2117.wildycraft.qa;

import io.github.ike2117.wildycraft.WildycraftMod;
import io.github.ike2117.wildycraft.client.compat.WildycraftConfigSession;
import io.github.ike2117.wildycraft.client.compat.WildycraftConfigSession.ConfigFile;
import io.github.ike2117.wildycraft.compat.ConfigFiles;
import io.github.ike2117.wildycraft.compat.PrayerAltarOffering;
import io.github.ike2117.wildycraft.equipment.EquipmentSettings;
import io.github.ike2117.wildycraft.equipment.ScytheSettings;
import io.github.ike2117.wildycraft.equipment.ScytheSize;
import io.github.ike2117.wildycraft.equipment.ScytheTargetOverrides;
import io.github.ike2117.wildycraft.equipment.ScytheTargetRules;
import io.github.ike2117.wildycraft.world.teleport.HomeTeleportSettings;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import net.minecraft.client.gui.Font;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.EntityType;

/** What the optional config screens and recipe viewers share, which needs none of their mods. */
final class ConfigSessionTests {
    /** What the JEI category has between its margins. */
    private static final int JEI_TEXT_WIDTH = 166;

    /** How often each of two threads changes the file. */
    private static final int AT_ONCE = 60;

    private ConfigSessionTests() {
    }

    /** Works on the game's own files, and puts them back. */
    static void session(QaContext q) throws Exception {
        Map<Path, String> before = new LinkedHashMap<>();
        for (Path path : List.of(EquipmentSettings.file(), ScytheSettings.file(), ScytheTargetOverrides.file(),
                HomeTeleportSettings.file())) {
            before.put(path, Files.exists(path) ? Files.readString(path) : null);
        }
        try {
            q.client(() -> {
                savesTwice();
                limits();
            });
            q.waitServer("the new limits in the open world", 40,
                    () -> ScytheTargetOverrides.of(q.level().getServer()).rules().thresholds().largeMinWidth() == 6.0F);
            q.client(() -> QaContext.expectLog("config-session", () -> {
                unknownMobs();
                dimensions();
                tooManyDimensions();
                brokenFiles();
                brokenMeanwhile();
                fullFiles();
            }));
            sizesAndLimitsAtOnce(q);
            failedReload(q);
        } finally {
            restore(before);
            q.server(() -> ScytheTargetOverrides.of(q.level().getServer()).reload());
        }
        offeringsFit(q);
    }

    private static void restore(Map<Path, String> files) throws IOException {
        for (Map.Entry<Path, String> file : files.entrySet()) {
            if (file.getValue() == null) {
                Files.deleteIfExists(file.getKey());
            } else {
                Files.writeString(file.getKey(), file.getValue());
            }
        }
    }

    /** YACL's screen stays open after a save, so a value can go back to what it was when the screen was opened. */
    private static void savesTwice() throws IOException {
        Files.writeString(ScytheSettings.file(), "{\"attackDamage\": 50, \"other\": true}");
        WildycraftConfigSession session = WildycraftConfigSession.load();
        session.setScytheAttackDamage(60);
        QaContext.equal(session.save().size(), 0, "notices of the first save");
        QaContext.equal(ScytheSettings.read(ScytheSettings.file()), 60, "damage after the first save");
        session.setScytheAttackDamage(50);
        QaContext.equal(session.save().size(), 0, "notices of the second save");
        QaContext.equal(ScytheSettings.read(ScytheSettings.file()), 50, "damage put back in the same screen");
        QaContext.check(Files.readString(ScytheSettings.file()).contains("\"other\":true"), "saving should keep unknown content");
    }

    private static void limits() throws IOException {
        Path file = ScytheTargetOverrides.file();
        // Far above any mob, to have no large ones.
        String content = "{\"thresholds\": {\"largeVolume\": 50000, \"note\": 1}, \"overrides\": {\"minecraft:pig\": \"large\"}}";
        Files.writeString(file, content);
        WildycraftConfigSession session = WildycraftConfigSession.load();
        session.setLargeVolume(session.largeVolume());
        QaContext.equal(session.save().size(), 0, "notices without changes");
        QaContext.equal(Files.readString(file), content, "the targets file without changes");
        session.setMediumMinWidth(5.0F);
        QaContext.equal(session.save().size(), 1, "notices of limits in the wrong order");
        QaContext.equal(Files.readString(file), content, "the targets file after refused limits");
        QaContext.equal(session.mediumMinWidth(), 0.8F, "a limit after a refused save");
        session.setMediumMinWidth(5.0F);
        session.setLargeMinWidth(6.0F);
        QaContext.equal(session.save().size(), 0, "notices of limits put in order");
        String saved = Files.readString(file);
        QaContext.check(saved.contains("minecraft:pig") && saved.contains("note") && saved.contains("50000"),
                "saving limits should keep the rest of the file, got " + saved);
    }

    private static void unknownMobs() throws IOException {
        Files.writeString(ScytheTargetOverrides.file(), "{\"overrides\": {\"absentmod:hydra\": \"large\"}}");
        QaContext.check(WildycraftConfigSession.load().editable(ConfigFile.SCYTHE_TARGETS), "a size for an unknown mob is no error");
    }

    private static void dimensions() throws IOException {
        Path file = HomeTeleportSettings.file();
        List<String> ids = List.of("z:last", "a:first", "m:middle", "b:second");
        QaContext.check(HomeTeleportSettings.save(ids), "saving dimensions should succeed");
        WildycraftConfigSession session = WildycraftConfigSession.load();
        QaContext.equal(session.barredDimensions(), ids, "dimensions in the order of the file");
        String before = Files.readString(file);
        // Refused again, not taken for saved the second time.
        List<String> invalid = List.of("the_nether", "not valid", "");
        for (int i = 0; i < 2; i++) {
            session.setBarredDimensions(invalid);
            QaContext.equal(session.save().size(), 1, "notices of an invalid dimension, save " + i);
            QaContext.equal(Files.readString(file), before, "the file after an invalid dimension");
            QaContext.equal(session.barredDimensions(), ids, "dimensions after a refused save");
        }
        List<String> typed = List.of("the_nether", "", " minecraft:the_nether ", "\u2003", "\u2003the_end\u2003");
        session.setBarredDimensions(typed);
        QaContext.equal(session.save().size(), 0, "notices of short ids");
        QaContext.equal(session.barredDimensions(), typed, "the list as typed, which YACL must see as saved");
        QaContext.equal(List.copyOf(HomeTeleportSettings.read(file, problem -> { })),
                List.of("minecraft:the_nether", "minecraft:the_end"), "dimensions saved");
        // The same dimensions in full are no change, so a file that differs by now is left alone.
        Files.writeString(file, before);
        session.setBarredDimensions(List.of("minecraft:the_nether", "minecraft:the_end"));
        QaContext.equal(session.save().size(), 0, "notices of the same dimensions in full");
        QaContext.equal(Files.readString(file), before, "the file after saving the same dimensions");
    }

    private static List<String> numbered(int count) {
        return IntStream.range(0, count).mapToObj(i -> "test:d" + i).toList();
    }

    /** A longer list from the file is shown whole and stays, but no such list can be saved. */
    private static void tooManyDimensions() throws IOException {
        Path file = HomeTeleportSettings.file();
        List<String> most = numbered(HomeTeleportSettings.MAX_DIMENSIONS);
        List<String> tooMany = numbered(HomeTeleportSettings.MAX_DIMENSIONS + 2);
        String content = "{\"barredDimensions\": [\"" + String.join("\", \"", tooMany) + "\"]}";
        Files.writeString(file, content);
        WildycraftConfigSession session = WildycraftConfigSession.load();
        QaContext.equal(session.barredDimensions(), tooMany, "a long list from the file");
        QaContext.check(session.tooManyDimensions(tooMany).isEmpty(), "a long list from the file should not block the screen");
        QaContext.equal(session.save().size(), 0, "notices of a long list left as it is");
        session.setBarredDimensions(numbered(HomeTeleportSettings.MAX_DIMENSIONS + 1));
        QaContext.equal(session.save().size(), 1, "notices of a list still too long");
        QaContext.equal(Files.readString(file), content, "the file with a long list");
        session.setBarredDimensions(most);
        QaContext.equal(session.save().size(), 0, "notices of the longest list");
        QaContext.equal(List.copyOf(HomeTeleportSettings.read(file, problem -> { })), most, "the longest list saved");
    }

    private static void brokenFiles() throws IOException {
        Map<ConfigFile, Path> files = Map.of(ConfigFile.EQUIPMENT, EquipmentSettings.file(), ConfigFile.SCYTHE,
                ScytheSettings.file(), ConfigFile.SCYTHE_TARGETS, ScytheTargetOverrides.file(), ConfigFile.HOME_TELEPORT,
                HomeTeleportSettings.file());
        for (String broken : List.of("{broken", "[]", "{\"armorDamageScale\": 99, \"attackDamage\": \"5\", "
                + "\"includeConventionBosses\": 3, \"barredDimensions\": [\"the nether\"]}")) {
            for (Path file : files.values()) {
                Files.writeString(file, broken);
            }
            WildycraftConfigSession session = WildycraftConfigSession.load();
            QaContext.equal(session.save().size(), 0, "notices without changes to " + broken);
            for (Map.Entry<ConfigFile, Path> file : files.entrySet()) {
                QaContext.check(!session.editable(file.getKey()), file.getKey() + " should not be editable with " + broken);
                QaContext.equal(Files.readString(file.getValue()), broken, "the content of " + file.getKey());
            }
        }
    }

    /** Files that were fine when the screen opened, but not any more when it saves; and broken ones a screen saves anyway. */
    private static void brokenMeanwhile() throws IOException {
        Map<Path, String> wrong = Map.of(EquipmentSettings.file(), "{\"armorDamageScale\": \"2\"}",
                ScytheSettings.file(), "{\"attackDamage\": 1e999999999999}",
                ScytheTargetOverrides.file(), "{\"includeConventionBosses\": \"no\"}",
                HomeTeleportSettings.file(), "{\"barredDimensions\": \"the_nether\"}");
        for (Path file : wrong.keySet()) {
            Files.writeString(file, "{}");
        }
        WildycraftConfigSession openedBefore = WildycraftConfigSession.load();
        for (Map.Entry<Path, String> file : wrong.entrySet()) {
            Files.writeString(file.getKey(), file.getValue());
        }
        WildycraftConfigSession openedAfter = WildycraftConfigSession.load();
        for (WildycraftConfigSession session : List.of(openedBefore, openedAfter)) {
            changeAll(session);
            QaContext.equal(session.save().size(), 4, "notices of files with errors in them");
            for (Map.Entry<Path, String> file : wrong.entrySet()) {
                QaContext.equal(Files.readString(file.getKey()), file.getValue(), "the content of " + file.getKey());
            }
        }
        // Even once the files are fine again, as the screen shows defaults instead of what they hold.
        for (Path file : wrong.keySet()) {
            Files.writeString(file, "{}");
        }
        changeAll(openedAfter);
        QaContext.equal(openedAfter.save().size(), 4, "notices of a screen opened with broken files");
        changeAll(openedBefore);
        QaContext.equal(openedBefore.save().size(), 0, "notices of a retry with repaired files");
    }

    private static void changeAll(WildycraftConfigSession session) {
        session.setArmorDamageScale(3.5);
        session.setScytheAttackDamage(77);
        session.setIncludeConventionBosses(false);
        session.setBarredDimensions(List.of("minecraft:the_end"));
    }

    /** Files that would grow past what the game reads again. */
    private static void fullFiles() throws IOException {
        Path file = EquipmentSettings.file();
        List<String> problems = new ArrayList<>();
        QaContext.check(ConfigFiles.writeAtomic(file, "\"\u00e9\"", 4, problems::add), "four bytes should fit into four");
        QaContext.check(!ConfigFiles.writeAtomic(file, "\"\u00e9 \"", 4, problems::add), "five bytes in four characters should not fit");
        QaContext.equal(Files.readString(file), "\"\u00e9\"", "the file after five bytes");
        QaContext.equal(problems.size(), 1, "problems with five bytes: " + problems);

        for (Path path : List.of(EquipmentSettings.file(), ScytheSettings.file(), HomeTeleportSettings.file())) {
            Files.writeString(path, filled("{\"filler\": \"", "\"}", 1 << 16));
        }
        // Far more line breaks once saved, as this file is written for people to edit.
        String sizes = IntStream.range(0, 48_000).mapToObj(i -> "\"m:" + i + "\":\"large\"").collect(Collectors.joining(","));
        Files.writeString(ScytheTargetOverrides.file(), "{\"overrides\": {" + sizes + "}}");
        Map<Path, String> full = contents();
        WildycraftConfigSession session = WildycraftConfigSession.load();
        changeAll(session);
        QaContext.equal(session.save().size(), 4, "notices of full files");
        QaContext.equal(contents(), full, "the full files");
        noLeftovers();
    }

    /** Runs the waiting tasks of the server, the reload among them, where its error is expected. */
    private static void reloadsBroken(MinecraftServer server, CountDownLatch broken, AtomicBoolean reloaded) {
        try {
            QaContext.expectLog("config-reload", () -> {
                await(broken);
                server.managedBlock(reloaded::get);
            });
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private static String filled(String start, String end, int bytes) {
        return start + "a".repeat(bytes - start.length() - end.length()) + end;
    }

    private static Map<Path, String> contents() throws IOException {
        Map<Path, String> contents = new LinkedHashMap<>();
        for (Path path : List.of(EquipmentSettings.file(), ScytheSettings.file(), ScytheTargetOverrides.file(),
                HomeTeleportSettings.file())) {
            contents.put(path, Files.readString(path));
        }
        return contents;
    }

    private static void noLeftovers() throws IOException {
        try (Stream<Path> files = Files.list(ScytheTargetOverrides.file().getParent())) {
            QaContext.equal(files.filter(path -> path.toString().endsWith(".tmp")).toList(), List.of(), "temporary files left");
        }
    }

    /** The settings screen and the scythe commands change one file from two threads; no change may get lost. */
    private static void sizesAndLimitsAtOnce(QaContext q) throws Exception {
        Path file = ScytheTargetOverrides.file();
        Files.deleteIfExists(file);
        List<EntityType<?>> types = BuiltInRegistries.ENTITY_TYPE.stream().limit(AT_ONCE).collect(Collectors.<EntityType<?>>toList());
        CountDownLatch start = new CountDownLatch(1);
        CompletableFuture<Integer> screen = CompletableFuture.supplyAsync(() -> {
            await(start);
            int saved = 0;
            for (int i = 1; i <= AT_ONCE; i++) {
                ScytheTargetRules.Thresholds limits = new ScytheTargetRules.Thresholds(1.0F, 1.0F, 100.0F + i, 2.0F);
                saved += ScytheTargetOverrides.saveRules(file, false, limits, WildycraftMod.LOGGER::error) ? 1 : 0;
            }
            return saved;
        });
        try {
            q.server(() -> {
                ScytheTargetOverrides overrides = ScytheTargetOverrides.of(q.level().getServer());
                start.countDown();
                for (EntityType<?> type : types) {
                    QaContext.equal(overrides.set(type, ScytheSize.MEDIUM), ScytheTargetOverrides.Change.SAVED, "size of " + type);
                }
            });
        } finally {
            // Even after a failure, as the caller puts the files back next. Throws nothing, which would hide that failure.
            start.countDown();
            screen.handle((saved, error) -> true).completeOnTimeout(false, 30, TimeUnit.SECONDS).join();
        }
        // Done by now, or it took too long.
        QaContext.equal(screen.get(0, TimeUnit.SECONDS), AT_ONCE, "limits saved at the same time");
        ScytheTargetRules rules = ScytheTargetOverrides.readFromDisk(file, WildycraftMod.LOGGER::error);
        QaContext.equal(rules.listed().size(), types.size(), "sizes in the file after both");
        QaContext.equal(rules.thresholds().largeVolume(), 100.0F + AT_ONCE, "the last limit in the file after both");
        QaContext.check(!rules.bossesLarge(), "the boss setting in the file after both");
        noLeftovers();
    }

    private static void await(CountDownLatch latch) {
        try {
            QaContext.check(latch.await(10, TimeUnit.SECONDS), "waited too long for the other thread");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        }
    }

    /** The file breaks after the screen saved it, but before the open world reads it. */
    private static void failedReload(QaContext q) throws Exception {
        Path file = ScytheTargetOverrides.file();
        Files.deleteIfExists(file);
        q.client(() -> {
            QaCompat.clearToasts(q.mc);
            MinecraftServer server = q.level().getServer();
            CountDownLatch broken = new CountDownLatch(1);
            AtomicBoolean reloaded = new AtomicBoolean();
            // Keeps the server from the reload, which comes after this, until the file is broken.
            server.execute(() -> reloadsBroken(server, broken, reloaded));
            try {
                WildycraftConfigSession session = WildycraftConfigSession.load();
                session.setLargeVolume(70.0F);
                QaContext.equal(session.save().size(), 0, "notices of a save that works");
                Files.writeString(file, "{\"overrides\": ");
            } finally {
                server.execute(() -> reloaded.set(true));
                broken.countDown();
            }
        });
        q.waitClient("the message that the open world could not load the file", 40, () -> QaCompat.hasSettingsToast(q.mc));
        q.client(() -> QaCompat.clearToasts(q.mc));
    }

    /** The longest line is that of Boss Remains at a Gilded altar. */
    private static void offeringsFit(QaContext q) {
        List<PrayerAltarOffering> offerings = q.server(PrayerAltarOffering::collectOfferings);
        q.client(() -> {
            Font font = q.mc.font;
            for (PrayerAltarOffering offering : offerings) {
                int gilded = font.width(PrayerAltarOffering.gildedLabel()) + font.width(offering.gildedXp());
                int dark = font.width(PrayerAltarOffering.darkLabel()) + font.width(offering.darkXp());
                QaContext.check(Math.max(gilded, dark) + 4 <= JEI_TEXT_WIDTH,
                        offering.offering() + " needs " + gilded + " and " + dark + " pixels in JEI");
                QaContext.check(font.width(offering.baseLine()) <= JEI_TEXT_WIDTH - 23, "base line of " + offering.offering());
            }
        });
    }
}
