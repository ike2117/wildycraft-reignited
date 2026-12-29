package io.github.ike2117.wildycraft.client.compat;

import io.github.ike2117.wildycraft.WildycraftMod;
import io.github.ike2117.wildycraft.compat.ServerCompat;
import io.github.ike2117.wildycraft.equipment.EquipmentSettings;
import io.github.ike2117.wildycraft.equipment.ScytheSettings;
import io.github.ike2117.wildycraft.equipment.ScytheTargetOverrides;
import io.github.ike2117.wildycraft.equipment.ScytheTargetRules;
import io.github.ike2117.wildycraft.world.teleport.HomeTeleportSettings;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

/**
 * The settings in WildyCraft's files while a config screen is open. A file is only written if its settings were changed,
 * and never if it has errors in it.
 */
public final class WildycraftConfigSession {
    /** The lowest limit the screens offer, as YACL shows three decimal places. A lower one in the file is kept. */
    public static final float MIN_THRESHOLD = 0.001F;
    private static final int MAX_INVALID_SHOWN = 3;

    /** The files the settings are in. */
    public enum ConfigFile {
        EQUIPMENT(EquipmentSettings.file()),
        SCYTHE(ScytheSettings.file()),
        SCYTHE_TARGETS(ScytheTargetOverrides.file()),
        HOME_TELEPORT(HomeTeleportSettings.file());

        private final Path path;

        ConfigFile(Path path) {
            this.path = path;
        }

        private String fileName() {
            return path.getFileName().toString();
        }

        /** Why the settings in this file cannot be changed. */
        public Component brokenWarning() {
            return Component.translatable("config.wildycraft.error.broken_file", fileName()).withStyle(ChatFormatting.RED);
        }
    }

    private final Set<ConfigFile> broken = EnumSet.noneOf(ConfigFile.class);

    // What the files hold, brought up to date by each save, as YACL's screen stays open after one that works. A value
    // that could not be saved goes back to this.
    private double savedArmorDamageScale;
    private int savedScytheAttackDamage;
    private boolean savedIncludeConventionBosses;
    private ScytheTargetRules.Thresholds savedThresholds;
    private List<String> savedBarredDimensions;
    private List<String> savedCanonicalDimensions;

    private double armorDamageScale;
    private int scytheAttackDamage;
    private boolean includeConventionBosses;
    private float mediumVolume;
    private float mediumMinWidth;
    private float largeVolume;
    private float largeMinWidth;
    private List<String> barredDimensions;

    private WildycraftConfigSession() {
        savedArmorDamageScale = EquipmentSettings.read(ConfigFile.EQUIPMENT.path, problemsOf(ConfigFile.EQUIPMENT));
        savedScytheAttackDamage = ScytheSettings.read(ConfigFile.SCYTHE.path, problemsOf(ConfigFile.SCYTHE));
        ScytheTargetRules rules = ScytheTargetOverrides.readFromDisk(ConfigFile.SCYTHE_TARGETS.path,
                problemsOf(ConfigFile.SCYTHE_TARGETS));
        savedIncludeConventionBosses = rules.bossesLarge();
        savedThresholds = rules.thresholds();
        savedBarredDimensions = List.copyOf(HomeTeleportSettings.read(ConfigFile.HOME_TELEPORT.path,
                problemsOf(ConfigFile.HOME_TELEPORT)));
        savedCanonicalDimensions = savedBarredDimensions;

        armorDamageScale = savedArmorDamageScale;
        scytheAttackDamage = savedScytheAttackDamage;
        includeConventionBosses = savedIncludeConventionBosses;
        mediumVolume = savedThresholds.mediumVolume();
        mediumMinWidth = savedThresholds.mediumMinWidth();
        largeVolume = savedThresholds.largeVolume();
        largeMinWidth = savedThresholds.largeMinWidth();
        barredDimensions = savedBarredDimensions;
    }

    /** Reads WildyCraft's files as they are now. */
    public static WildycraftConfigSession load() {
        return new WildycraftConfigSession();
    }

    private Consumer<String> problemsOf(ConfigFile file) {
        return problem -> {
            broken.add(file);
            WildycraftMod.LOGGER.error("The settings screen leaves {} alone: {}", file.fileName(), problem);
        };
    }

    /** Whether the settings in a file can be changed: not if there are errors in it, which saving would wipe out. */
    public boolean editable(ConfigFile file) {
        return !broken.contains(file);
    }

    /** Whether {@code value} is a dimension id, or empty, which the file leaves out. */
    public static boolean isValidDimensionEntry(String value) {
        String text = value.strip();
        return text.isEmpty() || ServerCompat.normalizedId(text) != null;
    }

    /** What to tell the player if there are more dimensions than can be saved. A longer list from the file may stay. */
    public Optional<Component> tooManyDimensions(List<String> values) {
        return values.size() <= HomeTeleportSettings.MAX_DIMENSIONS || values.equals(savedBarredDimensions) ? Optional.empty()
                : Optional.of(Component.translatable("config.wildycraft.error.too_many_dimensions",
                        HomeTeleportSettings.MAX_DIMENSIONS));
    }

    /** What the list of barred dimensions does, and how many it holds. */
    public static Component barredDimensionsDescription() {
        return Component.translatable("config.wildycraft.option.barred_dimensions.desc", HomeTeleportSettings.MAX_DIMENSIONS);
    }

    public double armorDamageScale() {
        return armorDamageScale;
    }

    public void setArmorDamageScale(double value) {
        this.armorDamageScale = Math.max(EquipmentSettings.MIN_ARMOR_DAMAGE_SCALE,
                Math.min(EquipmentSettings.MAX_ARMOR_DAMAGE_SCALE, value));
    }

    public int scytheAttackDamage() {
        return scytheAttackDamage;
    }

    public void setScytheAttackDamage(int value) {
        this.scytheAttackDamage = Math.max(1, Math.min(ScytheSettings.MAX_ATTACK_DAMAGE, value));
    }

    public boolean includeConventionBosses() {
        return includeConventionBosses;
    }

    public void setIncludeConventionBosses(boolean value) {
        this.includeConventionBosses = value;
    }

    public float mediumVolume() {
        return mediumVolume;
    }

    public void setMediumVolume(float value) {
        this.mediumVolume = value;
    }

    public float mediumMinWidth() {
        return mediumMinWidth;
    }

    public void setMediumMinWidth(float value) {
        this.mediumMinWidth = value;
    }

    public float largeVolume() {
        return largeVolume;
    }

    public void setLargeVolume(float value) {
        this.largeVolume = value;
    }

    public float largeMinWidth() {
        return largeMinWidth;
    }

    public void setLargeMinWidth(float value) {
        this.largeMinWidth = value;
    }

    public List<String> barredDimensions() {
        return barredDimensions;
    }

    public void setBarredDimensions(List<String> values) {
        this.barredDimensions = List.copyOf(values);
    }

    /** Saves the changes, and tells the player of any that could not be. True if there were none of those. */
    public boolean saveAndNotify() {
        List<Component> notices = save();
        notices.forEach(WildycraftConfigSession::notify);
        return notices.isEmpty();
    }

    /** Shows a message on top of any screen. */
    public static void notify(Component message) {
        Minecraft minecraft = Minecraft.getInstance();
        Component title = Component.translatable("config.wildycraft.notice.title");
        //? if >=26.1 {
        minecraft.getToastManager().addToast(SystemToast.multiline(minecraft,
                SystemToast.SystemToastId.PERIODIC_NOTIFICATION, title, message));
        //?} elif >=1.21 {
        /*minecraft.getToasts().addToast(SystemToast.multiline(minecraft,
                SystemToast.SystemToastId.PERIODIC_NOTIFICATION, title, message));
        *///?} else {
        /*minecraft.getToasts().addToast(SystemToast.multiline(minecraft,
                SystemToast.SystemToastIds.PERIODIC_NOTIFICATION, title, message));
        *///?}
    }

    /** Writes the files whose settings changed, and returns what the player should know of. */
    public List<Component> save() {
        List<Component> notices = new ArrayList<>();
        saveArmorDamageScale(notices);
        saveScytheAttackDamage(notices);
        saveScytheTargets(notices);
        saveBarredDimensions(notices);
        return notices;
    }

    /** Whether a file had errors in it, with a notice of that. The screens do not offer its settings; this makes sure. */
    private boolean refuses(ConfigFile file, List<Component> notices) {
        if (editable(file)) {
            return false;
        }
        notices.add(file.brokenWarning());
        return true;
    }

    private static Component notSaved(ConfigFile file) {
        return Component.translatable("config.wildycraft.notice.not_saved", file.fileName());
    }

    private void saveArmorDamageScale(List<Component> notices) {
        if (Double.compare(armorDamageScale, savedArmorDamageScale) == 0) {
            return;
        }
        if (!refuses(ConfigFile.EQUIPMENT, notices)) {
            if (EquipmentSettings.save(armorDamageScale)) {
                savedArmorDamageScale = armorDamageScale;
            } else {
                notices.add(notSaved(ConfigFile.EQUIPMENT));
            }
        }
        armorDamageScale = savedArmorDamageScale;
    }

    private void saveScytheAttackDamage(List<Component> notices) {
        if (scytheAttackDamage == savedScytheAttackDamage) {
            return;
        }
        if (!refuses(ConfigFile.SCYTHE, notices)) {
            if (ScytheSettings.save(scytheAttackDamage)) {
                savedScytheAttackDamage = scytheAttackDamage;
            } else {
                notices.add(notSaved(ConfigFile.SCYTHE));
            }
        }
        scytheAttackDamage = savedScytheAttackDamage;
    }

    private void saveScytheTargets(List<Component> notices) {
        ScytheTargetRules.Thresholds limits = new ScytheTargetRules.Thresholds(
                mediumVolume, mediumMinWidth, largeVolume, largeMinWidth);
        if (includeConventionBosses == savedIncludeConventionBosses && limits.equals(savedThresholds)) {
            return;
        }
        if (writeScytheTargets(limits, notices)) {
            savedIncludeConventionBosses = includeConventionBosses;
            savedThresholds = limits;
            reloadOpenWorld();
        }
        includeConventionBosses = savedIncludeConventionBosses;
        mediumVolume = savedThresholds.mediumVolume();
        mediumMinWidth = savedThresholds.mediumMinWidth();
        largeVolume = savedThresholds.largeVolume();
        largeMinWidth = savedThresholds.largeMinWidth();
    }

    private boolean writeScytheTargets(ScytheTargetRules.Thresholds limits, List<Component> notices) {
        if (refuses(ConfigFile.SCYTHE_TARGETS, notices)) {
            return false;
        }
        if (!limits.inOrder()) {
            notices.add(Component.translatable("config.wildycraft.notice.large_below_medium"));
            return false;
        }
        boolean saved = ScytheTargetOverrides.saveRules(ConfigFile.SCYTHE_TARGETS.path, includeConventionBosses, limits,
                WildycraftMod.LOGGER::error);
        if (!saved) {
            notices.add(notSaved(ConfigFile.SCYTHE_TARGETS));
        }
        return saved;
    }

    /** The other files need a restart. The one for scythe targets counts at once in the player's own world. */
    private static void reloadOpenWorld() {
        Minecraft minecraft = Minecraft.getInstance();
        IntegratedServer server = minecraft.getSingleplayerServer();
        if (server == null) {
            return;
        }
        server.execute(() -> {
            if (!ScytheTargetOverrides.of(server).reload()) {
                minecraft.execute(() -> notify(Component.translatable("config.wildycraft.notice.not_reloaded",
                        ConfigFile.SCYTHE_TARGETS.fileName())));
            }
        });
    }

    private void saveBarredDimensions(List<Component> notices) {
        if (barredDimensions.equals(savedBarredDimensions)) {
            return;
        }
        List<String> ids = refuses(ConfigFile.HOME_TELEPORT, notices) ? null : checkedDimensions(notices);
        if (ids == null) {
            barredDimensions = savedBarredDimensions;
            return;
        }
        // The list stays as the player typed it, short ids and empty entries included, or YACL would call it unsaved.
        if (ids.equals(savedCanonicalDimensions)) {
            savedBarredDimensions = barredDimensions;
            return;
        }
        if (HomeTeleportSettings.save(ids)) {
            savedBarredDimensions = barredDimensions;
            savedCanonicalDimensions = ids;
        } else {
            notices.add(notSaved(ConfigFile.HOME_TELEPORT));
            barredDimensions = savedBarredDimensions;
        }
    }

    /** The full ids of the dimensions, or null with a notice. Cloth Config refuses such lists itself, YACL cannot. */
    @Nullable
    private List<String> checkedDimensions(List<Component> notices) {
        Optional<Component> tooMany = tooManyDimensions(barredDimensions);
        if (tooMany.isPresent()) {
            notices.add(tooMany.get());
            return null;
        }
        List<String> invalid = barredDimensions.stream().filter(id -> !isValidDimensionEntry(id))
                .limit(MAX_INVALID_SHOWN).toList();
        if (!invalid.isEmpty()) {
            notices.add(Component.translatable("config.wildycraft.notice.invalid_dimensions", String.join(", ", invalid)));
            return null;
        }
        List<String> ids = HomeTeleportSettings.canonicalIds(barredDimensions, WildycraftMod.LOGGER::error);
        if (ids == null) {
            notices.add(notSaved(ConfigFile.HOME_TELEPORT));
        }
        return ids;
    }
}
