package wildycraft.qa;

import java.io.File;
import java.net.URI;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Stream;

/**
 * The checks of the packaged-jar probe, run once on the server thread when the production server has started. Each
 * loader's {@code PackagedProbe} mod reports what its mod list says, and qa/packaged/probe.gradle stops the server
 * afterwards. Never part of a release.
 */
final class Probe {
    /** A loaded mod: its version and the file it came from. */
    record LoadedMod(String version, Path file) {
    }

    private Probe() {
    }

    /**
     * @param production whether the loader says that this is not a development environment
     * @param dedicatedServer whether the loader says that this is a dedicated server
     * @param mods every loaded mod by its id
     */
    static void run(boolean production, boolean dedicatedServer, Map<String, LoadedMod> mods) {
        try {
            Path results = Path.of(required("results"));
            String nonce = required("nonce");
            Checks checks = new Checks();
            checks.section("environment", () -> environment(checks, production, dedicatedServer));
            checks.section("mods", () -> mods(checks, mods));
            checks.section("release jar", () -> {
                try (ReleaseJar jar = new ReleaseJar(releaseJar())) {
                    checks.section("resource pack", () -> resourcePack(checks, jar));
                    checks.section("mixins", () -> MixinChecks.run(checks, jar, required("minecraft")));
                    checks.section("references", () -> LinkChecks.run(checks, jar));
                }
            });
            checks.write(results, nonce);
            System.out.println("QA probe finished, all passed=" + checks.allPassed());
        } catch (Throwable t) {
            // Without a complete result file the Gradle side fails.
            System.out.println("QA probe could not record results");
            t.printStackTrace(System.out);
        }
    }

    private static String required(String name) {
        String value = System.getProperty("wildycraft.qa." + name);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException("missing system property wildycraft.qa." + name);
        }
        return value;
    }

    static List<String> list(String name) {
        return List.of(required(name).split(","));
    }

    private static Path releaseJar() throws Exception {
        return Path.of(required("releaseJar")).toRealPath();
    }

    private static void environment(Checks checks, boolean production, boolean dedicatedServer) throws Exception {
        checks.check("loader is not a development environment", production, "production=" + production);
        checks.check("loader runs a dedicated server", dedicatedServer, "dedicatedServer=" + dedicatedServer);
        // Everything the JVM and the loader were started with has to come from the installed server.
        Path libraries = Path.of(required("libraries")).toRealPath();
        List<String> entries = Stream.of("java.class.path", "jdk.module.path", "legacyClassPath")
                .flatMap(key -> Stream.of(System.getProperty(key, "").split(File.pathSeparator)))
                // The JVM puts "." where nothing was given. That is the run folder, which holds no classes.
                .filter(entry -> !entry.isBlank() && !entry.equals(".")).distinct().toList();
        List<String> foreign = new ArrayList<>();
        for (String entry : entries) {
            if (!Path.of(entry).toRealPath().startsWith(libraries)) {
                foreign.add(entry);
            }
        }
        checks.check("class and module paths hold only the installed server", !entries.isEmpty() && foreign.isEmpty(),
                entries.size() + " entries, foreign=" + foreign);
    }

    private static void mods(Checks checks, Map<String, LoadedMod> mods) throws Exception {
        Path jar = releaseJar();
        LoadedMod wildycraft = mods.get("wildycraft");
        checks.check("wildycraft loads from the staged release jar", wildycraft != null && wildycraft.file().toRealPath().equals(jar),
                "file=" + (wildycraft == null ? null : wildycraft.file()) + " expected=" + jar);
        String version = wildycraft == null ? null : wildycraft.version();
        checks.check("wildycraft version matches the built project", required("version").equals(version),
                "version=" + version + " expected=" + required("version"));

        for (String mod : list("requiredMods")) {
            LoadedMod loaded = mods.get(mod);
            checks.check("required mod " + mod + " is loaded from mods/", loaded != null
                    && loaded.file().toRealPath().startsWith(jar.getParent()), "loaded=" + loaded);
        }
        // Nothing else may stand in for something a player lacks. The loader's own mods and nested jars are fine.
        Path project = Path.of(required("projectDir")).toRealPath();
        Path unpacked = jar.getParent().resolveSibling(".cache"); // Where NeoForge puts jars that are nested in mods.
        Map<String, Path> stray = new TreeMap<>();
        for (Map.Entry<String, LoadedMod> mod : mods.entrySet()) {
            Path file = mod.getValue().file();
            if (file.getFileSystem() == project.getFileSystem() && file.toRealPath().startsWith(project)
                    && !file.toRealPath().startsWith(jar.getParent()) && !file.toRealPath().startsWith(unpacked)) {
                stray.put(mod.getKey(), file);
            }
        }
        checks.check("no mod comes from the project's own output", stray.isEmpty(), mods.size() + " mods, stray=" + stray);

        for (String name : list("entryClasses")) {
            // union:/path/to/mods/wildycraft.jar%23123!/ or file:/path/to/mods/wildycraft.jar
            URI source = Class.forName(name).getProtectionDomain().getCodeSource().getLocation().toURI();
            String path = String.valueOf(source.getSchemeSpecificPart());
            checks.check("class " + name.substring(name.lastIndexOf('.') + 1) + " comes from the release jar",
                    path.contains(jar.toString()), "source=" + source);
        }
    }

    /** What the 3D weapon needs on every version. Gradle has compared the contents with this version's sources. */
    private static void resourcePack(Checks checks, ReleaseJar jar) {
        List<String> files = new ArrayList<>(List.of("pack.mcmeta", "pack.png",
                "assets/wildycraft/textures/item/scythe_of_vitur_icon.png"));
        for (String weapon : List.of("scythe_of_vitur", "mithril_scimitar", "adamant_scimitar", "rune_scimitar",
                "dragon_scimitar", "abyssal_whip", "abyssal_tentacle")) {
            files.add("assets/wildycraft/models/item/" + weapon + ".json");
            files.add("assets/wildycraft/models/item/" + weapon + "_in_hand.json");
            files.add("assets/wildycraft/textures/item/" + weapon + "_model.png");
            if (!required("minecraft").startsWith("1.")) {
                files.add("assets/wildycraft/items/" + weapon + ".json");
            }
        }
        for (String file : files) {
            String path = "resourcepacks/wildycraft_3d/" + file;
            checks.check("release jar holds " + path, jar.has(path), "3D weapon resource pack");
        }
    }
}
