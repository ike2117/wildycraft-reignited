package wildycraft.qa;

import java.io.File;
import java.nio.file.Path;
import java.util.List;
import net.fabricmc.api.DedicatedServerModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;

/**
 * Test-only Fabric mod that qa/packaged/probe.gradle installs next to the packaged Wildycraft release jar. It runs
 * every check from the dedicated server's mod initialization, before any world, EULA or network setup, writes the
 * results and exits the JVM. Never part of a release.
 */
public final class PackagedProbe implements DedicatedServerModInitializer {
    @Override
    public void onInitializeServer() {
        int status = 1;
        try {
            Path results = Path.of(required("wildycraft.qa.results"));
            String nonce = required("wildycraft.qa.nonce");
            Checks checks = new Checks();
            checks.section("environment", () -> environment(checks));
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

        for (String file : List.of("pack.mcmeta", "pack.png", "assets/wildycraft/items/scythe_of_vitur.json",
                "assets/wildycraft/models/item/scythe_of_vitur.json", "assets/wildycraft/models/item/scythe_of_vitur_in_hand.json",
                "assets/wildycraft/textures/item/scythe_of_vitur_icon.png", "assets/wildycraft/textures/item/scythe_of_vitur_model.png")) {
            String path = "resourcepacks/scythe_3d/" + file;
            checks.check("release jar holds " + path, wildycraft.findPath(path).isPresent(), "3D scythe resource pack");
        }

        for (String mod : List.of("architectury", "fabric-api", "trinkets")) {
            checks.check("required mod " + mod + " is loaded", loader.isModLoaded(mod), "loaded=" + loader.isModLoaded(mod));
        }

        for (String name : List.of("io.github.ike2117.wildycraft.WildycraftMod", "io.github.ike2117.wildycraft.fabric.WildycraftFabric")) {
            Path source = Path.of(Class.forName(name).getProtectionDomain().getCodeSource().getLocation().toURI()).toRealPath();
            checks.check("class " + name.substring(name.lastIndexOf('.') + 1) + " comes from the release jar",
                    source.equals(expectedJar), "source=" + source);
        }
        Path projectDir = Path.of(required("wildycraft.qa.projectDir")).toRealPath();
        List<String> projectEntries = List.of(System.getProperty("java.class.path").split(File.pathSeparator)).stream()
                .map(e -> Path.of(e).toAbsolutePath().normalize())
                .filter(e -> e.startsWith(projectDir) && !e.startsWith(projectDir.resolve(".gradle")))
                .map(Path::toString).toList();
        checks.check("JVM class path holds no project output", projectEntries.isEmpty(), "entries=" + projectEntries);
    }
}
