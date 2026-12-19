package wildycraft.qa;

import io.github.ike2117.wildycraft.config.WildycraftConfig;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import net.minecraft.world.entity.MobCategory;
import net.fabricmc.loader.api.FabricLoader;

/**
 * config/wildycraft.properties through the public API and the real Fabric config directory of the isolated run
 * folder: defaults written on first launch, explicit values honored, invalid values read as defaults, and files that
 * cannot be read left byte-for-byte unchanged.
 */
final class ConfigChecks {
    private ConfigChecks() {
    }

    static Path verifiedConfigFile() throws Exception {
        Path dir = FabricLoader.getInstance().getConfigDir();
        Path file = dir.resolve("wildycraft.properties");
        if (!dir.toRealPath().equals(Path.of("").toRealPath().resolve("config")) || Files.isSymbolicLink(file)) {
            throw new IllegalStateException("Refusing to change config outside the isolated run folder: " + file);
        }
        return file;
    }

    static void run(Checks checks) throws Exception {
        Path file = verifiedConfigFile();
        Path dir = file.getParent();

        // Mod initialization loaded the configuration from an empty config folder.
        String initial = Files.exists(file) ? Files.readString(file) : "<missing>";
        checks.check("config: first launch writes defaults", initial.contains("useVanillaBalanceMode=false")
                && initial.contains("EnableHealthBoosts=true")
                && initial.contains("EnableAlternateCobbleRecipe=false")
                && initial.contains("useQuartzRecipe=false") && initial.contains("useLapisRecipe=false"), initial);
        values(checks, "config: first launch values", false, true, false, false);

        checks.check("travel defaults", WildycraftConfig.enableRunescapeSleeping()
                && WildycraftConfig.enableRunescapeSpawning() && !WildycraftConfig.useCustomSeed()
                && WildycraftConfig.customSeed() == "Runescape".hashCode(), initial);
        checks.check("parity defaults", initial.contains("EnableRunescapeParticleEffects=true")
                && initial.contains("OverrideVanillaSpawnCaps=false") && initial.contains("Animal\\ Spawn\\ Cap=10")
                && WildycraftConfig.enableRunescapeParticleEffects() && !WildycraftConfig.overrideVanillaSpawnCaps()
                && WildycraftConfig.animalSpawnCap() == 10 && MobCategory.CREATURE.getMaxInstancesPerChunk() == 10, initial);
        parity(checks, "parity: overrides", file,
                "EnableRunescapeParticleEffects=false\nOverrideVanillaSpawnCaps=true\nAnimal\\ Spawn\\ Cap= 25 \n", false, true, 25, 25);
        parity(checks, "parity: cap ignored without override", file,
                "OverrideVanillaSpawnCaps=false\nAnimal\\ Spawn\\ Cap=25\n", true, false, 25, 10);
        parity(checks, "parity: invalid values read as defaults", file,
                "EnableRunescapeParticleEffects=maybe\nOverrideVanillaSpawnCaps=TRUE\nAnimal\\ Spawn\\ Cap=lots\n", true, true, 10, 10);
        parity(checks, "parity: cap of at least one", file,
                "OverrideVanillaSpawnCaps=true\nAnimal\\ Spawn\\ Cap=-3\n", true, true, 1, 1);
        write(file, "EnableRunescapeSleeping=false\nEnableRunescapeSpawning=false\nUseCustomSeed=true\nSeed=-42  \n");
        WildycraftConfig.load();
        checks.check("travel overrides", !WildycraftConfig.enableRunescapeSleeping()
                && !WildycraftConfig.enableRunescapeSpawning() && WildycraftConfig.useCustomSeed()
                && WildycraftConfig.customSeed() == -42, Files.readString(file));

        write(file, "EnableHealthBoosts=false\nEnableAlternateCobbleRecipe=true\nsomeOtherOption=42\n");
        WildycraftConfig.load();
        values(checks, "config: explicit values honored", false, false, true, false);
        String completed = Files.readString(file);
        checks.check("config: explicit value and unknown key kept, missing defaults added",
                completed.contains("EnableHealthBoosts=false") && completed.contains("EnableAlternateCobbleRecipe=true")
                        && completed.contains("someOtherOption=42") && completed.contains("useVanillaBalanceMode=false")
                        && completed.contains("useQuartzRecipe=false") && completed.contains("useLapisRecipe=false"), completed);

        write(file, "useQuartzRecipe=false\nuseLapisRecipe=true\n");
        WildycraftConfig.load();
        checks.check("config: lapis independent of quartz",
                WildycraftConfig.useLapisRecipe() && !WildycraftConfig.useQuartzRecipe(), Files.readString(file));

        unchanged(checks, "config: TRUE is case-insensitive", file,
                "useVanillaBalanceMode=TRUE\nEnableHealthBoosts=true\nEnableAlternateCobbleRecipe=TRUE\nuseQuartzRecipe=TRUE\nuseLapisRecipe=TRUE\n",
                true, true, true, true);
        unchanged(checks, "config: invalid booleans read as defaults", file,
                "useVanillaBalanceMode=maybe\nEnableHealthBoosts=yes\nEnableAlternateCobbleRecipe=nope\nuseQuartzRecipe=1\nuseLapisRecipe=1\n",
                false, true, false, false);
        unchanged(checks, "config: malformed escape kept, defaults used", file, "EnableHealthBoosts=false\nbad=\\uZZZZ\n", false, true, false, false);
        unchanged(checks, "config: truncated escape kept, defaults used", file,
                "useVanillaBalanceMode=true\nEnableHealthBoosts=false\nuseQuartzRecipe=true\nuseLapisRecipe=true\nx=\\u12", false, true, false, false);
        byte[] badUtf8 = {'E', 'n', 'a', 'b', 'l', 'e', 'H', 'e', 'a', 'l', 't', 'h', 'B', 'o', 'o', 's', 't', 's', '=', 'f', 'a', 'l', 's', 'e',
                '\n', (byte) 0xFF, (byte) 0xFE, 'x', '=', '1', '\n'};
        unchanged(checks, "config: invalid UTF-8 kept, defaults used", file, badUtf8, false, true, false, false);

        Files.delete(file);
        Files.delete(dir);
        WildycraftConfig.load();
        checks.check("config: missing config folder recreated with defaults", Files.exists(file)
                && Files.readString(file).contains("EnableHealthBoosts=true")
                && Files.readString(file).contains("EnableAlternateCobbleRecipe=false")
                && Files.readString(file).contains("useQuartzRecipe=false") && Files.readString(file).contains("useLapisRecipe=false"), "exists=" + Files.exists(file));
        values(checks, "config: recreated values", false, true, false, false);
        checks.check("parity: recreated values", WildycraftConfig.enableRunescapeParticleEffects()
                && !WildycraftConfig.overrideVanillaSpawnCaps() && WildycraftConfig.animalSpawnCap() == 10
                && MobCategory.CREATURE.getMaxInstancesPerChunk() == 10
                && Files.readString(file).contains("Animal\\ Spawn\\ Cap=10"), Files.readString(file));
    }

    /** Particle and spawn cap options, and the animal cap that MobCategory.CREATURE then reports; other caps never change. */
    private static void parity(Checks checks, String name, Path file, String content,
                               boolean particles, boolean override, int cap, int creatureCap) throws Exception {
        write(file, content);
        WildycraftConfig.load();
        int creature = MobCategory.CREATURE.getMaxInstancesPerChunk();
        int monster = MobCategory.MONSTER.getMaxInstancesPerChunk();
        checks.check(name, WildycraftConfig.enableRunescapeParticleEffects() == particles
                        && WildycraftConfig.overrideVanillaSpawnCaps() == override && WildycraftConfig.animalSpawnCap() == cap
                        && creature == creatureCap && monster == 70,
                "particles=" + WildycraftConfig.enableRunescapeParticleEffects() + " override=" + WildycraftConfig.overrideVanillaSpawnCaps()
                        + " cap=" + WildycraftConfig.animalSpawnCap() + " creature=" + creature + " monster=" + monster);
    }

    private static void unchanged(Checks checks, String name, Path file, String content,
                                  boolean vanilla, boolean health, boolean altCobble, boolean quartz) throws Exception {
        unchanged(checks, name, file, ("EnableRunescapeSleeping=true\nEnableRunescapeSpawning=true\nUseCustomSeed=false\nSeed=Runescape\n"
                + "EnableRunescapeParticleEffects=true\nOverrideVanillaSpawnCaps=false\nAnimal\\ Spawn\\ Cap=10\n" + content).getBytes(StandardCharsets.UTF_8), vanilla, health, altCobble, quartz);
    }

    private static void unchanged(Checks checks, String name, Path file, byte[] content,
                                  boolean vanilla, boolean health, boolean altCobble, boolean quartz) throws Exception {
        // Start from the opposite values so a load that keeps stale values cannot pass.
        write(file, "useVanillaBalanceMode=" + !vanilla + "\nEnableHealthBoosts=" + !health
                + "\nEnableAlternateCobbleRecipe=" + !altCobble + "\nuseQuartzRecipe=" + !quartz + "\nuseLapisRecipe=" + !quartz + "\n");
        WildycraftConfig.load();
        Files.write(file, content);
        WildycraftConfig.load();
        values(checks, name, vanilla, health, altCobble, quartz);
        checks.check(name + ": file unchanged", Arrays.equals(content, Files.readAllBytes(file)), "bytes=" + Files.size(file));
    }

    private static void values(Checks checks, String name, boolean vanilla, boolean health, boolean altCobble, boolean quartz) {
        boolean v = WildycraftConfig.useVanillaBalanceMode();
        boolean h = WildycraftConfig.enableHealthBoosts();
        boolean c = WildycraftConfig.enableAlternateCobbleRecipe();
        boolean q = WildycraftConfig.useQuartzRecipe();
        checks.check(name, v == vanilla && h == health && c == altCobble && q == quartz && WildycraftConfig.useLapisRecipe() == quartz,
                "useVanillaBalanceMode=" + v + " EnableHealthBoosts=" + h
                        + " EnableAlternateCobbleRecipe=" + c + " useQuartzRecipe=" + q + " useLapisRecipe=" + WildycraftConfig.useLapisRecipe()
                        + " (expected " + vanilla + "/" + health + "/" + altCobble + "/" + quartz + ")");
    }

    private static void write(Path file, String content) throws Exception {
        Files.writeString(file, content, StandardCharsets.UTF_8);
    }
}
