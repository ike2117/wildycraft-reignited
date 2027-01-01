package io.github.ike2117.wildycraft;

import dev.architectury.registry.CreativeTabRegistry;
import dev.architectury.registry.registries.DeferredRegister;
import io.github.ike2117.wildycraft.equipment.ProgressionStats.ArmorPiece;
import io.github.ike2117.wildycraft.equipment.ProgressionStats.MetalBlock;
import io.github.ike2117.wildycraft.equipment.ProgressionStats.ToolTier;
import io.github.ike2117.wildycraft.prayer.PrayerAltarBlock;
import io.github.ike2117.wildycraft.prayer.PrayerPotions;
import io.github.ike2117.wildycraft.prayer.WoodenAltars;
import io.github.ike2117.wildycraft.world.block.GielinorWood;
import io.github.ike2117.wildycraft.world.block.StarWindowBlock;
import io.github.ike2117.wildycraft.world.block.TimberedPlasterBlock;
import io.github.ike2117.wildycraft.world.block.VillageBlocks;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;

/**
 * The mod's own creative tab, with all of its items by kind. They are in vanilla's tabs as well. A new item has to be put into a group
 * here, and the test {@code creative.own_tab} fails for one that is not.
 */
public final class WildycraftTab {
    public static final String ID = "wildycraft";
    private static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(WildycraftMod.MOD_ID, Registries.CREATIVE_MODE_TAB);
    private static final String ICON = "dragon_scimitar";

    private static final List<String> TOOLS = List.of("_scimitar", "_pickaxe", "_hatchet", "_shovel", "_hoe");
    /** What is above the metals. */
    private static final List<String> SPECIAL = List.of("abyssal_whip", "abyssal_tentacle", "scythe_of_vitur",
            "helm_of_neitiznot", "neitiznot_faceguard", "fighter_torso", "obsidian_platelegs", "bandos_chestplate", "bandos_tassets",
            "primordial_boots", "avernic_boots", "torva_full_helm", "torva_platebody", "torva_platelegs");
    private static final List<String> MATERIALS = List.of("raw_mithril", "raw_adamantite", "raw_runite",
            "mithril_bar", "adamant_bar", "rune_bar", "kraken_tentacle");
    private static final List<String> BONES = List.of("big_bones", "charred_bones", "ender_bones", "dragon_bones", "superior_bones", "boss_remains");
    /** A whole set, with %s for the wood. */
    private static final List<String> SET = List.of("%s_log", "%s_wood", "stripped_%s_log", "stripped_%s_wood", "%s_planks", "%s_stairs",
            "%s_slab", "%s_fence", "%s_fence_gate", "%s_door", "%s_trapdoor",
            //? if >=26.1
            "%s_shelf",
            "%s_sign", "%s_hanging_sign", "%s_boat", "%s_chest_boat");
    private static final List<String> TREE = List.of("%s_leaves", "%s_sapling");
    /** Woods of dead trees. */
    private static final Set<String> LEAFLESS = Set.of("charred", "bleached");
    private static final List<String> NATURE = List.of("yellow_mushroom_cap", "slate_mushroom_cap", "terracotta_mushroom_cap",
            "teal_mushroom_cap", "forinthry_cinder");
    private static final List<String> STONE = List.of("forinthry_stone", "forinthry_stone_stairs", "forinthry_stone_slab",
            "forinthry_stone_wall", "forinthry_bricks", "cracked_forinthry_bricks", "smouldering_forinthry_bricks",
            "forinthry_brick_stairs", "forinthry_brick_slab", "forinthry_brick_wall", "forinthry_pillar", "chiseled_forinthry_stone",
            "smouldering_chiseled_forinthry_stone");
    private static final List<String> OBELISK = List.of("obelisk_eye_runestone", "obelisk_trident_runestone", "obelisk_inlay_tile",
            "obelisk_lantern", "obelisk_capstone");

    private WildycraftTab() {
    }

    public static void register() {
        TABS.register(ID, () -> CreativeTabRegistry.create(builder -> builder
                .title(Component.translatable("itemGroup.wildycraft"))
                .icon(() -> new ItemStack(item(ICON)))
                .displayItems((parameters, output) -> fill(output))));
        TABS.register();
    }

    private static void fill(CreativeModeTab.Output output) {
        Set<Item> items = new LinkedHashSet<>();
        for (String name : names()) {
            Item item = item(name);
            if (item == Items.AIR) {
                WildycraftMod.LOGGER.error("The creative tab lists {}, which is no item", name);
            } else {
                items.add(item);
            }
        }
        // Those that Every Compat makes of other mods' woods, if it is there.
        BuiltInRegistries.ITEM.stream().filter(item -> item instanceof BlockItem block && isOfAnyWood(block.getBlock()))
                .forEach(items::add);
        items.forEach(item -> output.accept(new ItemStack(item)));
    }

    private static boolean isOfAnyWood(Block block) {
        return block instanceof PrayerAltarBlock || block instanceof TimberedPlasterBlock || block instanceof StarWindowBlock;
    }

    private static Set<String> names() {
        Set<String> names = new LinkedHashSet<>();
        for (ToolTier tier : ToolTier.values()) {
            TOOLS.forEach(tool -> names.add(tier.id() + tool));
            Stream.of(ArmorPiece.values()).map(ArmorPiece::id).filter(id -> id.startsWith(tier.id() + "_")).forEach(names::add);
        }
        names.addAll(SPECIAL);
        Stream.of(MetalBlock.values()).map(MetalBlock::id).forEach(names::add);
        names.addAll(MATERIALS);
        names.add("prayer_book");
        names.add("chronicle");
        names.addAll(BONES);
        for (PrayerPotions.Kind kind : PrayerPotions.Kind.values()) {
            for (int doses = PrayerPotions.DOSES; doses >= 1; doses--) {
                names.add(kind.path() + "_" + doses);
            }
        }
        names.addAll(List.of("prayer_altar", "dark_prayer_altar", "oak_prayer_altar"));
        WoodenAltars.all().keySet().forEach(wood -> names.add(wood + "_prayer_altar"));
        for (GielinorWood wood : GielinorWood.ALL) {
            SET.forEach(part -> names.add(part.formatted(wood.name())));
            if (!LEAFLESS.contains(wood.name())) {
                TREE.forEach(part -> names.add(part.formatted(wood.name())));
            }
        }
        names.addAll(NATURE);
        names.addAll(STONE);
        names.addAll(OBELISK);
        names.add("star_window");
        names.add("sandstone_star_window");
        VillageBlocks.timberedPlasters().keySet().forEach(wood -> names.add(wood + "_timbered_plaster"));
        VillageBlocks.woodenStarWindows().keySet().forEach(wood -> names.add(wood + "_star_window"));
        return names;
    }

    /** Air if there is none of that name. */
    private static Item item(String name) {
        //? if >=26.1 {
        return BuiltInRegistries.ITEM.getValue(WildycraftMod.id(name));
        //?} else {
        /*return BuiltInRegistries.ITEM.get(WildycraftMod.id(name));
        *///?}
    }
}
