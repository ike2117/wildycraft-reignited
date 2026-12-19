package wildycraft.qa;

import java.io.File;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import net.fabricmc.api.DedicatedServerModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;

/**
 * Test-only Fabric mod that qa/packaged/probe.gradle installs next to the packaged Wildycraft release jar. It runs
 * every check from the dedicated server's mod initialization, before any world, EULA or network setup, writes the
 * results and exits the JVM. Never part of a release.
 */
public final class PackagedProbe implements DedicatedServerModInitializer {
    /** Mods a release install of Wildycraft on Fabric Loader brings, besides this probe. No Fabric API. */
    private static final Set<String> EXPECTED_MODS = Set.of("fabricloader", "java", "minecraft", "mixinextras", "wildycraft",
            "wildycraft_qa_probe");

    @Override
    public void onInitializeServer() {
        int status = 1;
        try {
            Path results = Path.of(required("wildycraft.qa.results"));
            String nonce = required("wildycraft.qa.nonce");
            Checks checks = new Checks();
            checks.section("environment", () -> environment(checks));
            Reloaded data = new Reloaded();
            checks.section("data", () -> data.run(checks));
            checks.section("travel and terrain", () -> TravelTerrainChecks.run(checks, data.lookup));
            checks.section("knife", () -> KnifeChecks.run(checks));
            checks.section("config", () -> ConfigChecks.run(checks));
            checks.section("birds nest", () -> NestChecks.run(checks));
            checks.section("magic", () -> MagicChecks.run(checks));
            checks.section("food and ranged", () -> FoodRangedChecks.run(checks));
            checks.section("player state", () -> PlayerStateChecks.run(checks, data.lookup));
            checks.section("encounters", () -> EncounterChecks.run(checks));
            checks.section("structures and rewards", () -> StructuresRewardsChecks.run(checks));
            checks.write(results, nonce);
            status = checks.allPassed() ? 0 : 1;
            System.out.println("QA probe finished, all passed=" + checks.allPassed());
        } catch (Throwable t) {
            System.out.println("QA probe could not record results");
            t.printStackTrace(System.out);
            status = 2;
        } finally {
            System.out.flush();
            System.exit(status);
        }
    }

    private static String required(String property) {
        String value = System.getProperty(property);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException("missing system property " + property);
        }
        return value;
    }

    private static void environment(Checks checks) throws Exception {
        FabricLoader loader = FabricLoader.getInstance();
        checks.check("loader is not a development environment", !loader.isDevelopmentEnvironment(),
                "isDevelopmentEnvironment=" + loader.isDevelopmentEnvironment());

        ModContainer wildycraft = loader.getModContainer("wildycraft").orElseThrow();
        Path expectedJar = Path.of(required("wildycraft.qa.releaseJar")).toRealPath();
        List<Path> origin = wildycraft.getOrigin().getPaths();
        checks.check("wildycraft loads from the staged release jar", origin.size() == 1 && origin.get(0).toRealPath().equals(expectedJar),
                "origin=" + origin + " expected=" + expectedJar);
        String version = wildycraft.getMetadata().getVersion().getFriendlyString();
        String expectedVersion = required("wildycraft.qa.version");
        checks.check("wildycraft version matches the built project", version.equals(expectedVersion),
                "version=" + version + " expected=" + expectedVersion);

        List<String> mods = loader.getAllMods().stream().map(m -> m.getMetadata().getId()).sorted().toList();
        boolean fabricApi = loader.isModLoaded("fabric-api") || mods.stream().anyMatch(id -> id.equals("fabric") || id.startsWith("fabric-"));
        checks.check("no Fabric API module is loaded", !fabricApi, "mods=" + mods);
        checks.check("only loader, game and release mods are loaded", Set.copyOf(mods).equals(EXPECTED_MODS),
                "mods=" + mods + " expected=" + EXPECTED_MODS.stream().sorted().toList());

        for (String name : List.of("io.github.ike2117.wildycraft.WildycraftMod", "io.github.ike2117.wildycraft.fabric.WildycraftFabric")) {
            Path source = Path.of(Class.forName(name).getProtectionDomain().getCodeSource().getLocation().toURI()).toRealPath();
            checks.check("class " + name.substring(name.lastIndexOf('.') + 1) + " comes from the release jar",
                    source.equals(expectedJar), "source=" + source);
        }
        Path projectDir = Path.of(required("wildycraft.qa.projectDir")).toRealPath();
        List<String> projectEntries = List.of(System.getProperty("java.class.path").split(File.pathSeparator)).stream()
                .filter(e -> Path.of(e).toAbsolutePath().normalize().startsWith(projectDir)).toList();
        checks.check("JVM class path holds no project output", projectEntries.isEmpty(), "entries=" + projectEntries);
    }
}
