package io.github.ike2117.wildycraft.neoforge.client.compat;

import io.github.ike2117.wildycraft.client.compat.WildycraftConfigSession;
import io.github.ike2117.wildycraft.client.compat.WildycraftConfigSession.ConfigFile;
import io.github.ike2117.wildycraft.equipment.EquipmentSettings;
import io.github.ike2117.wildycraft.equipment.ScytheSettings;
import io.github.ike2117.wildycraft.equipment.ScytheTargetRules;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Supplier;
import me.shedaniel.clothconfig2.api.AbstractConfigListEntry;
import me.shedaniel.clothconfig2.api.ConfigBuilder;
import me.shedaniel.clothconfig2.api.ConfigCategory;
import me.shedaniel.clothconfig2.api.ConfigEntryBuilder;
import me.shedaniel.clothconfig2.gui.entries.FloatListEntry;
import me.shedaniel.clothconfig2.impl.builders.SubCategoryBuilder;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Fallback in-game config screen using Cloth Config API. Only loaded when YACL is absent and Cloth Config is present. */
final class ClothConfigScreen {
    private ClothConfigScreen() {
    }

    static Screen create(Screen parent) {
        WildycraftConfigSession session = WildycraftConfigSession.load();
        ConfigBuilder builder = ConfigBuilder.create()
                .setParentScreen(parent)
                .setTitle(Component.translatable("config.wildycraft.title"))
                .setSavingRunnable(session::saveAndNotify);
        ConfigEntryBuilder entries = builder.entryBuilder();
        addEquipmentCategory(builder, entries, session);
        addHomeTeleportCategory(builder, entries, session);
        return builder.build();
    }

    private static void addEquipmentCategory(ConfigBuilder builder, ConfigEntryBuilder entries,
            WildycraftConfigSession session) {
        ConfigCategory category = builder.getOrCreateCategory(Component.translatable("config.wildycraft.category.equipment"));
        category.addEntry(localFiles(entries));
        if (session.editable(ConfigFile.EQUIPMENT)) {
            category.addEntry(armorDamageScale(entries, session));
        } else {
            category.addEntry(warning(entries, ConfigFile.EQUIPMENT));
        }
        if (session.editable(ConfigFile.SCYTHE)) {
            category.addEntry(scytheAttackDamage(entries, session));
        } else {
            category.addEntry(warning(entries, ConfigFile.SCYTHE));
        }
        if (session.editable(ConfigFile.SCYTHE_TARGETS)) {
            category.addEntry(scytheTargets(entries, session));
        } else {
            category.addEntry(warning(entries, ConfigFile.SCYTHE_TARGETS));
        }
    }

    /** Says that a server someone else runs has settings of its own. */
    private static AbstractConfigListEntry<?> localFiles(ConfigEntryBuilder entries) {
        return entries.startTextDescription(Component.translatable("config.wildycraft.local_files")).build();
    }

    /** Stands in for the options of a file with errors in it, which cannot be changed. */
    private static AbstractConfigListEntry<?> warning(ConfigEntryBuilder entries, ConfigFile file) {
        return entries.startTextDescription(file.brokenWarning()).build();
    }

    private static AbstractConfigListEntry<?> armorDamageScale(ConfigEntryBuilder entries, WildycraftConfigSession session) {
        return entries.startDoubleField(
                        Component.translatable("config.wildycraft.option.armor_damage_scale"),
                        session.armorDamageScale())
                .setDefaultValue(EquipmentSettings.DEFAULT_ARMOR_DAMAGE_SCALE)
                .setMin(EquipmentSettings.MIN_ARMOR_DAMAGE_SCALE)
                .setMax(EquipmentSettings.MAX_ARMOR_DAMAGE_SCALE)
                .setTooltip(Component.translatable("config.wildycraft.option.armor_damage_scale.desc"))
                .requireRestart()
                .setSaveConsumer(session::setArmorDamageScale)
                .build();
    }

    private static AbstractConfigListEntry<?> scytheAttackDamage(ConfigEntryBuilder entries, WildycraftConfigSession session) {
        return entries.startIntField(
                        Component.translatable("config.wildycraft.option.scythe_attack_damage"),
                        session.scytheAttackDamage())
                .setDefaultValue(ScytheSettings.DEFAULT_ATTACK_DAMAGE)
                .setMin(1)
                .setMax(ScytheSettings.MAX_ATTACK_DAMAGE)
                .setTooltip(Component.translatable("config.wildycraft.option.scythe_attack_damage.desc"))
                .requireRestart()
                .setSaveConsumer(session::setScytheAttackDamage)
                .build();
    }

    private static AbstractConfigListEntry<?> scytheTargets(ConfigEntryBuilder entries, WildycraftConfigSession session) {
        ScytheTargetRules.Thresholds defaults = ScytheTargetRules.Thresholds.DEFAULT;
        SubCategoryBuilder sub = entries.startSubCategory(Component.translatable("config.wildycraft.group.scythe_targets"))
                .setTooltip(Component.translatable("config.wildycraft.group.scythe_targets.desc"))
                .setExpanded(true);
        sub.add(entries.startBooleanToggle(
                        Component.translatable("config.wildycraft.option.include_convention_bosses"),
                        session.includeConventionBosses())
                .setDefaultValue(true)
                .setTooltip(Component.translatable("config.wildycraft.option.include_convention_bosses.desc"))
                .setSaveConsumer(session::setIncludeConventionBosses)
                .build());
        FloatListEntry mediumVolume = threshold(entries, "medium_volume", session.mediumVolume(), defaults.mediumVolume(),
                session::setMediumVolume, () -> 0.0F);
        FloatListEntry mediumMinWidth = threshold(entries, "medium_min_width", session.mediumMinWidth(),
                defaults.mediumMinWidth(), session::setMediumMinWidth, () -> 0.0F);
        sub.add(mediumVolume);
        sub.add(mediumMinWidth);
        sub.add(threshold(entries, "large_volume", session.largeVolume(), defaults.largeVolume(),
                session::setLargeVolume, mediumVolume::getValue));
        sub.add(threshold(entries, "large_min_width", session.largeMinWidth(), defaults.largeMinWidth(),
                session::setLargeMinWidth, mediumMinWidth::getValue));
        return sub.build();
    }

    /** A limit that has to be at least {@code medium}, which is read again whenever Cloth Config checks the value. */
    private static FloatListEntry threshold(ConfigEntryBuilder entries, String key, float current, float defaultValue,
            Consumer<Float> setter, Supplier<Float> medium) {
        return entries.startFloatField(Component.translatable("config.wildycraft.option." + key), current)
                .setDefaultValue(defaultValue)
                .setMin(Math.min(current, WildycraftConfigSession.MIN_THRESHOLD))
                .setErrorSupplier(value -> value >= medium.get()
                        ? Optional.empty()
                        : Optional.of(Component.translatable("config.wildycraft.error.large_below_medium")))
                .setTooltip(Component.translatable("config.wildycraft.option." + key + ".desc"))
                .setSaveConsumer(setter)
                .build();
    }

    private static void addHomeTeleportCategory(ConfigBuilder builder, ConfigEntryBuilder entries,
            WildycraftConfigSession session) {
        ConfigCategory category = builder.getOrCreateCategory(
                Component.translatable("config.wildycraft.category.home_teleport"));
        category.addEntry(localFiles(entries));
        if (!session.editable(ConfigFile.HOME_TELEPORT)) {
            category.addEntry(warning(entries, ConfigFile.HOME_TELEPORT));
            return;
        }
        category.addEntry(entries.startStrList(
                        Component.translatable("config.wildycraft.option.barred_dimensions"),
                        session.barredDimensions())
                .setDefaultValue(List.of())
                .setTooltip(WildycraftConfigSession.barredDimensionsDescription())
                .setErrorSupplier(session::tooManyDimensions)
                .setCellErrorSupplier(value -> WildycraftConfigSession.isValidDimensionEntry(value)
                        ? Optional.empty()
                        : Optional.of(Component.translatable("config.wildycraft.error.invalid_dimension")))
                .requireRestart()
                .setSaveConsumer(session::setBarredDimensions)
                .build());
    }
}
