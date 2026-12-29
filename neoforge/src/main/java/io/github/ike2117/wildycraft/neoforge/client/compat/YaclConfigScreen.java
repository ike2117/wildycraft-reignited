package io.github.ike2117.wildycraft.neoforge.client.compat;

import dev.isxander.yacl3.api.ConfigCategory;
import dev.isxander.yacl3.api.LabelOption;
import dev.isxander.yacl3.api.ListOption;
import dev.isxander.yacl3.api.Option;
import dev.isxander.yacl3.api.OptionDescription;
import dev.isxander.yacl3.api.OptionFlag;
import dev.isxander.yacl3.api.OptionGroup;
import dev.isxander.yacl3.api.YetAnotherConfigLib;
import dev.isxander.yacl3.api.controller.DoubleFieldControllerBuilder;
import dev.isxander.yacl3.api.controller.FloatFieldControllerBuilder;
import dev.isxander.yacl3.api.controller.IntegerFieldControllerBuilder;
import dev.isxander.yacl3.api.controller.StringControllerBuilder;
import dev.isxander.yacl3.api.controller.TickBoxControllerBuilder;
import io.github.ike2117.wildycraft.client.compat.WildycraftConfigSession;
import io.github.ike2117.wildycraft.client.compat.WildycraftConfigSession.ConfigFile;
import io.github.ike2117.wildycraft.equipment.EquipmentSettings;
import io.github.ike2117.wildycraft.equipment.ScytheSettings;
import io.github.ike2117.wildycraft.equipment.ScytheTargetRules;
import io.github.ike2117.wildycraft.world.teleport.HomeTeleportSettings;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Builds WildyCraft's in-game config screen using YetAnotherConfigLib. Only loaded when YACL is installed. */
final class YaclConfigScreen {
    private YaclConfigScreen() {
    }

    static Screen create(Screen parent) {
        WildycraftConfigSession session = WildycraftConfigSession.load();
        return YetAnotherConfigLib.createBuilder()
                .title(Component.translatable("config.wildycraft.title"))
                .category(equipmentCategory(session))
                .category(homeTeleportCategory(session))
                .save(() -> saveAndRefresh(parent, session))
                .build()
                .generateScreen(parent);
    }

    /**
     * YACL takes all as saved once this returns, and would leave a refused value on screen beside a Done button. So this
     * opens a new screen with what the files hold. At once, not by {@link Minecraft#execute}, which on some versions
     * would run after YACL has asked for a restart, and close that question.
     */
    private static void saveAndRefresh(Screen parent, WildycraftConfigSession session) {
        if (!session.saveAndNotify()) {
            Minecraft.getInstance().setScreen(create(parent));
        }
    }

    private static ConfigCategory equipmentCategory(WildycraftConfigSession session) {
        ConfigCategory.Builder category = ConfigCategory.createBuilder()
                .name(Component.translatable("config.wildycraft.category.equipment"))
                .tooltip(Component.translatable("config.wildycraft.category.equipment.tooltip"))
                .option(LabelOption.create(Component.translatable("config.wildycraft.local_files")));
        warnIfBroken(category, session, ConfigFile.EQUIPMENT);
        warnIfBroken(category, session, ConfigFile.SCYTHE);
        warnIfBroken(category, session, ConfigFile.SCYTHE_TARGETS);
        return category.option(armorDamageScale(session))
                .option(scytheAttackDamage(session))
                .group(scytheTargetsGroup(session))
                .build();
    }

    /** The options of a file with errors in it are greyed out; this says why. */
    private static void warnIfBroken(ConfigCategory.Builder category, WildycraftConfigSession session, ConfigFile file) {
        if (!session.editable(file)) {
            category.option(LabelOption.create(file.brokenWarning()));
        }
    }

    private static Option<Double> armorDamageScale(WildycraftConfigSession session) {
        return Option.<Double>createBuilder()
                .name(Component.translatable("config.wildycraft.option.armor_damage_scale"))
                .description(OptionDescription.of(Component.translatable("config.wildycraft.option.armor_damage_scale.desc")))
                .binding(EquipmentSettings.DEFAULT_ARMOR_DAMAGE_SCALE, session::armorDamageScale, session::setArmorDamageScale)
                .controller(opt -> DoubleFieldControllerBuilder.create(opt)
                        .range(EquipmentSettings.MIN_ARMOR_DAMAGE_SCALE, EquipmentSettings.MAX_ARMOR_DAMAGE_SCALE)
                        .formatValue(YaclConfigScreen::exact))
                .available(session.editable(ConfigFile.EQUIPMENT))
                .flag(OptionFlag.GAME_RESTART)
                .build();
    }

    private static Option<Integer> scytheAttackDamage(WildycraftConfigSession session) {
        return Option.<Integer>createBuilder()
                .name(Component.translatable("config.wildycraft.option.scythe_attack_damage"))
                .description(OptionDescription.of(Component.translatable("config.wildycraft.option.scythe_attack_damage.desc")))
                .binding(ScytheSettings.DEFAULT_ATTACK_DAMAGE, session::scytheAttackDamage, session::setScytheAttackDamage)
                .controller(opt -> IntegerFieldControllerBuilder.create(opt).range(1, ScytheSettings.MAX_ATTACK_DAMAGE))
                .available(session.editable(ConfigFile.SCYTHE))
                .flag(OptionFlag.GAME_RESTART)
                .build();
    }

    private static OptionGroup scytheTargetsGroup(WildycraftConfigSession session) {
        ScytheTargetRules.Thresholds defaults = ScytheTargetRules.Thresholds.DEFAULT;
        boolean editable = session.editable(ConfigFile.SCYTHE_TARGETS);
        return OptionGroup.createBuilder()
                .name(Component.translatable("config.wildycraft.group.scythe_targets"))
                .description(OptionDescription.of(Component.translatable("config.wildycraft.group.scythe_targets.desc")))
                .option(Option.<Boolean>createBuilder()
                        .name(Component.translatable("config.wildycraft.option.include_convention_bosses"))
                        .description(OptionDescription.of(Component.translatable("config.wildycraft.option.include_convention_bosses.desc")))
                        .binding(true, session::includeConventionBosses, session::setIncludeConventionBosses)
                        .controller(TickBoxControllerBuilder::create)
                        .available(editable)
                        .build())
                .option(thresholdOption("medium_volume", defaults.mediumVolume(), editable,
                        session::mediumVolume, session::setMediumVolume))
                .option(thresholdOption("medium_min_width", defaults.mediumMinWidth(), editable,
                        session::mediumMinWidth, session::setMediumMinWidth))
                .option(thresholdOption("large_volume", defaults.largeVolume(), editable,
                        session::largeVolume, session::setLargeVolume))
                .option(thresholdOption("large_min_width", defaults.largeMinWidth(), editable,
                        session::largeMinWidth, session::setLargeMinWidth))
                .build();
    }

    private static Option<Float> thresholdOption(String key, float defaultValue, boolean editable,
            Supplier<Float> getter, Consumer<Float> setter) {
        return Option.<Float>createBuilder()
                .name(Component.translatable("config.wildycraft.option." + key))
                .description(OptionDescription.of(Component.translatable("config.wildycraft.option." + key + ".desc")))
                .binding(defaultValue, getter, setter)
                .controller(opt -> FloatFieldControllerBuilder.create(opt)
                        .range(Math.min(getter.get(), WildycraftConfigSession.MIN_THRESHOLD), Float.MAX_VALUE)
                        .formatValue(YaclConfigScreen::exact))
                .available(editable)
                .build();
    }

    /** YACL would round to one decimal place, showing 1.75 as 1.8. */
    private static Component exact(Number value) {
        return Component.literal(value.toString());
    }

    private static ConfigCategory homeTeleportCategory(WildycraftConfigSession session) {
        ConfigCategory.Builder category = ConfigCategory.createBuilder()
                .name(Component.translatable("config.wildycraft.category.home_teleport"))
                .tooltip(Component.translatable("config.wildycraft.category.home_teleport.tooltip"))
                .option(LabelOption.create(Component.translatable("config.wildycraft.local_files")));
        warnIfBroken(category, session, ConfigFile.HOME_TELEPORT);
        return category.group(ListOption.<String>createBuilder()
                        .name(Component.translatable("config.wildycraft.option.barred_dimensions"))
                        .description(OptionDescription.of(WildycraftConfigSession.barredDimensionsDescription()))
                        .binding(List.of(), session::barredDimensions, session::setBarredDimensions)
                        .controller(StringControllerBuilder::create)
                        .initial("")
                        // Only keeps the player from adding more; a longer list from the file stays whole.
                        .maximumNumberOfEntries(HomeTeleportSettings.MAX_DIMENSIONS)
                        .available(session.editable(ConfigFile.HOME_TELEPORT))
                        .flag(OptionFlag.GAME_RESTART)
                        .build())
                .build();
    }
}
