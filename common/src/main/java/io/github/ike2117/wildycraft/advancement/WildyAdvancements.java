package io.github.ike2117.wildycraft.advancement;

import io.github.ike2117.wildycraft.WildycraftMod;
import io.github.ike2117.wildycraft.entity.mob.BlackKnightEntity;
import io.github.ike2117.wildycraft.entity.mob.DagannothEntity;
import io.github.ike2117.wildycraft.entity.mob.DarkArcherEntity;
import io.github.ike2117.wildycraft.entity.mob.DarkMageEntity;
import io.github.ike2117.wildycraft.entity.mob.DarkWizardEntity;
import io.github.ike2117.wildycraft.entity.mob.MaxedPlayerEntity;
import io.github.ike2117.wildycraft.entity.mob.PlayerKillerEntity;
import io.github.ike2117.wildycraft.entity.mob.RSGhastEntity;
import io.github.ike2117.wildycraft.entity.mob.RogueArcherEntity;
import io.github.ike2117.wildycraft.entity.mob.WhiteKnightEntity;
import io.github.ike2117.wildycraft.entity.mob.WildyMonster;
import io.github.ike2117.wildycraft.registry.ModItems;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.PlayerAdvancements;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
//? if >=1.21 {
import net.minecraft.advancements.AdvancementHolder;
//?} else {
/*import net.minecraft.advancements.Advancement;
*///?}

/**
 * The 1.7.10 achievements ({@code Wildycraft.initializeAchievements}) as advancements under {@code data/wildycraft/advancement}.
 * Each one has a single impossible criterion, {@code triggered}, which the hooks below award where the original called
 * {@code addStat}. Like 1.7.10's {@code StatFileWriter.canUnlockAchievement}, an advancement is only awarded once its
 * parent is done; the root, the "Wildycraft" page, completes on the player's first tick.
 */
public final class WildyAdvancements {
    public static final String CRITERION = "triggered";

    /** The root followed by the 40 achievements, in the order of {@code Wildycraft.initializeAchievements}. */
    public static final List<String> ALL_IDS = List.of("root",
            "artisan", "portal_magic", "traveler", "white_knight", "black_knight", "dagannoth_slayer", "good_axe",
            "pker", "good_boots", "maxed_player_get", "zaryte_get", "good_chestplate", "ghoul_slayer", "good_legs",
            "master_archer", "good_helmet", "expert_miner", "expert_smith", "expert_smith_1", "expert_smith_2",
            "expert_smith_3", "expert_smith_4", "expert_smith_5", "runecrafter", "expert_runecrafter", "staff_maker",
            "battle_staff_maker", "battle_master", "mystic_staff_maker", "custom_staff", "fire_wizard", "air_wizard",
            "water_wizard", "earth_wizard", "blood_wizard", "smoke_wizard", "polypore_wizard", "freeze_wizard",
            "experienced_runecrafter", "support_wizard");

    private WildyAdvancements() {
    }

    /** {@code EntityPlayer.addStat(achievement, 1)} on the server: awards {@code wildycraft:<path>} once its parent is done. */
    public static void award(Player player, String path) {
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return;
        }
        MinecraftServer server = serverPlayer.level().getServer();
        if (server == null) {
            return;
        }
        PlayerAdvancements progress = serverPlayer.getAdvancements();
        //? if >=1.21 {
        AdvancementHolder advancement = server.getAdvancements().get(WildycraftMod.id(path));
        if (advancement == null) {
            return;
        }
        var parentId = advancement.value().parent();
        if (parentId.isPresent()) {
            AdvancementHolder parent = server.getAdvancements().get(parentId.get());
            if (parent != null && !progress.getOrStartProgress(parent).isDone()) {
                return;
            }
        }
        //?} else {
        /*Advancement advancement = server.getAdvancements().getAdvancement(WildycraftMod.id(path));
        if (advancement == null) {
            return;
        }
        Advancement parent = advancement.getParent();
        if (parent != null && !progress.getOrStartProgress(parent).isDone()) {
            return;
        }
        *///?}
        progress.award(advancement, CRITERION);
    }

    /** {@code CraftingHandler.onCrafting}: taking a crafting result. */
    public static void onCrafted(Player player, ItemStack stack) {
        if (stack.isEmpty() || player.level().isClientSide()) {
            return;
        }
        if (is(stack, ModItems.DENSE_STONE)) award(player, "artisan");
        if (is(stack, ModItems.FREEZE_STAFF)) award(player, "freeze_wizard");
        if (is(stack, ModItems.RUNE_MED_HELM)) award(player, "expert_smith_1");
        if (is(stack, ModItems.RUNE_PLATEBODY)) award(player, "expert_smith_2");
        if (is(stack, ModItems.RUNE_PLATELEGS)) award(player, "expert_smith_3");
        if (is(stack, ModItems.RUNE_BOOTS)) award(player, "expert_smith_4");
        if (is(stack, ModItems.RUNE_LONGSWORD)) award(player, "expert_smith_5");
        if (is(stack, ModItems.PORTAL_ACTIVATOR)) award(player, "portal_magic");
        if (is(stack, ModItems.AIR_STAFF, ModItems.FIRE_STAFF, ModItems.EARTH_STAFF, ModItems.ICE_STAFF)) {
            award(player, "staff_maker");
        }
        if (is(stack, ModItems.AIR_RUNE, ModItems.WATER_RUNE, ModItems.FIRE_RUNE, ModItems.EARTH_RUNE)) {
            award(player, "runecrafter");
        }
        if (is(stack, ModItems.BODY_RUNE)) award(player, "experienced_runecrafter");
        if (is(stack, ModItems.BLOOD_RUNE, ModItems.DEATH_RUNE, ModItems.SOUL_RUNE)) award(player, "expert_runecrafter");
        if (is(stack, ModItems.AIR_BATTLESTAFF, ModItems.FIRE_BATTLESTAFF, ModItems.EARTH_BATTLESTAFF, ModItems.ICE_BATTLESTAFF)) {
            award(player, "battle_staff_maker");
        }
        if (is(stack, ModItems.MYSTIC_AIR_STAFF, ModItems.MYSTIC_FIRE_STAFF, ModItems.MYSTIC_EARTH_STAFF, ModItems.MYSTIC_ICE_STAFF)) {
            award(player, "mystic_staff_maker");
        }
        if (is(stack, ModItems.DEATH_STAFF, ModItems.BLOOD_STAFF, ModItems.POLYPORE_STAFF)) award(player, "custom_staff");
    }

    /** {@code CraftingHandler.onSmelting}: taking a furnace result. */
    public static void onSmelted(Player player, ItemStack stack) {
        if (!stack.isEmpty() && !player.level().isClientSide() && is(stack, ModItems.RUNE_BAR)) {
            award(player, "expert_smith");
        }
    }

    /** The staves' {@code onPlayerStoppedUsing}, after at least one blast was fired on the server. */
    public static void onSpellCast(Player player, Item staff) {
        String path = staff == ModItems.FIRE_STAFF.get() ? "fire_wizard"
                : staff == ModItems.AIR_STAFF.get() ? "air_wizard"
                : staff == ModItems.ICE_STAFF.get() ? "water_wizard"
                : staff == ModItems.EARTH_STAFF.get() ? "earth_wizard"
                : staff == ModItems.BLOOD_STAFF.get() || staff == ModItems.ANCIENT_BLOOD_STAFF.get() ? "blood_wizard"
                : staff == ModItems.DEATH_STAFF.get() || staff == ModItems.ANCIENT_DEATH_STAFF.get() ? "smoke_wizard"
                : staff == ModItems.POLYPORE_STAFF.get() ? "polypore_wizard"
                : staff == ModItems.BODY_STAFF.get() ? "support_wizard"
                : null;
        if (path != null) {
            award(player, path);
        }
    }

    /** The {@code onDeath} of the mobs that award an achievement to the player who killed them. */
    public static void onMobKilled(WildyMonster mob, DamageSource source) {
        if (!(source.getEntity() instanceof Player player)) {
            return;
        }
        String path = mob instanceof BlackKnightEntity ? "white_knight"
                : mob instanceof WhiteKnightEntity ? "black_knight"
                : mob instanceof DagannothEntity ? "dagannoth_slayer"
                : mob instanceof PlayerKillerEntity ? "pker"
                : mob instanceof MaxedPlayerEntity ? "maxed_player_get"
                : mob instanceof RSGhastEntity ? "ghoul_slayer"
                // Any player kill, not only a ranged one, as in EntityDarkArcher.onDeath.
                : mob instanceof DarkArcherEntity ? "master_archer"
                : mob instanceof DarkMageEntity || mob instanceof DarkWizardEntity ? "battle_master"
                : null;
        if (path != null) {
            award(player, path);
        }
    }

    /** The rare drops of {@code dropFewItems} that award an achievement to the player who killed the mob. */
    public static void onMobDrop(WildyMonster mob, DamageSource source, ItemStack stack) {
        if (source == null || !(source.getEntity() instanceof Player player)) {
            return;
        }
        String path = mob instanceof DagannothEntity && is(stack, ModItems.DRAGON_HATCHET) ? "good_axe"
                : mob instanceof PlayerKillerEntity && is(stack, ModItems.DRAGON_BOOTS) ? "good_boots"
                : mob instanceof MaxedPlayerEntity && is(stack, ModItems.ZARYTE_BOW) ? "zaryte_get"
                : mob instanceof MaxedPlayerEntity && is(stack, ModItems.DRAGON_PLATEBODY) ? "good_chestplate"
                : mob instanceof RSGhastEntity && is(stack, ModItems.DRAGON_PLATELEGS) ? "good_legs"
                : (mob instanceof DarkArcherEntity || mob instanceof RogueArcherEntity) && is(stack, ModItems.DRAGON_MED_HELM) ? "good_helmet"
                : null;
        if (path != null) {
            award(player, path);
        }
    }

    @SafeVarargs
    private static boolean is(ItemStack stack, Supplier<? extends Item>... items) {
        for (Supplier<? extends Item> item : items) {
            if (stack.is(item.get())) {
                return true;
            }
        }
        return false;
    }
}
