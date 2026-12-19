package wildycraft.qa;

import io.github.ike2117.wildycraft.config.WildycraftConfig;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import net.fabricmc.loader.api.FabricLoader;

/**
 * config/wildycraft.properties through the public API and the real Fabric config directory of the isolated run
 * folder: defaults written on first launch, explicit values honored, invalid values read as defaults, and files that
 * cannot be read left byte-for-byte unchanged.
 */
final class ConfigChecks {
    private ConfigChecks() {
    }

    static void run(Checks checks) throws Exception {
        Path dir = FabricLoader.getInstance().getConfigDir();
        Path file = dir.resolve("wildycraft.properties");
        if (!dir.toRealPath().equals(Path.of("").toRealPath().resolve("config")) || Files.isSymbolicLink(file)) {
            throw new IllegalStateException("Refusing to change config outside the isolated run folder: " + file);
        }

        // Mod initialization loaded the configuration from an empty config folder.
        String initial = Files.exists(file) ? Files.readString(file) : "<missing>";
        checks.check("config: first launch writes defaults", initial.contains("useVanillaBalanceMode=false")
                && initial.contains("EnableHealthBoosts=true"), initial);
        values(checks, "config: first launch values", false, true);

        write(file, "EnableHealthBoosts=false\nsomeOtherOption=42\n");
        WildycraftConfig.load();
        values(checks, "config: explicit false honored", false, false);
        String completed = Files.readString(file);
        checks.check("config: explicit value and unknown key kept, missing default added",
                completed.contains("EnableHealthBoosts=false") && completed.contains("someOtherOption=42")
                        && completed.contains("useVanillaBalanceMode=false"), completed);

        unchanged(checks, "config: TRUE is case-insensitive", file, "useVanillaBalanceMode=TRUE\nEnableHealthBoosts=true\n", true, true);
        unchanged(checks, "config: invalid booleans read as defaults", file, "useVanillaBalanceMode=maybe\nEnableHealthBoosts=yes\n", false, true);
        unchanged(checks, "config: malformed escape kept, defaults used", file, "EnableHealthBoosts=false\nbad=\\uZZZZ\n", false, true);
        unchanged(checks, "config: truncated escape kept, defaults used", file,
                "useVanillaBalanceMode=true\nEnableHealthBoosts=false\nx=\\u12", false, true);
        byte[] badUtf8 = {'E', 'n', 'a', 'b', 'l', 'e', 'H', 'e', 'a', 'l', 't', 'h', 'B', 'o', 'o', 's', 't', 's', '=', 'f', 'a', 'l', 's', 'e',
                '\n', (byte) 0xFF, (byte) 0xFE, 'x', '=', '1', '\n'};
        unchanged(checks, "config: invalid UTF-8 kept, defaults used", file, badUtf8, false, true);

        Files.delete(file);
        Files.delete(dir);
        WildycraftConfig.load();
        checks.check("config: missing config folder recreated with defaults", Files.exists(file)
                && Files.readString(file).contains("EnableHealthBoosts=true"), "exists=" + Files.exists(file));
        values(checks, "config: recreated values", false, true);
    }

    private static void unchanged(Checks checks, String name, Path file, String content, boolean vanilla, boolean health) throws Exception {
        unchanged(checks, name, file, content.getBytes(StandardCharsets.UTF_8), vanilla, health);
    }

    private static void unchanged(Checks checks, String name, Path file, byte[] content, boolean vanilla, boolean health) throws Exception {
        // Start from the opposite values so a load that keeps stale values cannot pass.
        write(file, "useVanillaBalanceMode=" + !vanilla + "\nEnableHealthBoosts=" + !health + "\n");
        WildycraftConfig.load();
        Files.write(file, content);
        WildycraftConfig.load();
        values(checks, name, vanilla, health);
        checks.check(name + ": file unchanged", Arrays.equals(content, Files.readAllBytes(file)), "bytes=" + Files.size(file));
    }

    private static void values(Checks checks, String name, boolean vanilla, boolean health) {
        boolean v = WildycraftConfig.useVanillaBalanceMode();
        boolean h = WildycraftConfig.enableHealthBoosts();
        checks.check(name, v == vanilla && h == health, "useVanillaBalanceMode=" + v + " EnableHealthBoosts=" + h
                + " (expected " + vanilla + "/" + health + ")");
    }

    private static void write(Path file, String content) throws Exception {
        Files.writeString(file, content, StandardCharsets.UTF_8);
    }
}
