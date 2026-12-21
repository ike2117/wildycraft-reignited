package io.github.ike2117.wildycraft.prayer;

import dev.architectury.registry.CreativeTabRegistry;
import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.RegistrySupplier;
import io.github.ike2117.wildycraft.WildycraftMod;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
//? if >=26.1 {
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.component.Consumables;
//?}
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeSerializer;

/**
 * Prayer restore potions, after Old School RuneScape. Each comes in four doses as separate items, like OSRS's
 * {@code (4)} to {@code (1)}: drinking one dose leaves the next lower dose, and the last dose leaves a glass bottle.
 * Partial potions of one kind can be decanted in any crafting grid into as many full potions as their doses allow
 * ({@link PotionDecantingRecipe}). There are no brewing recipes.
 *
 * <ul>
 *   <li><b>Prayer potion</b>: restores {@code 7 + floor(level / 4)} Prayer points.</li>
 *   <li><b>Super restore</b>: restores {@code 8 + floor(level / 4)} Prayer points and, standing in for OSRS's drained
 *       stats, clears Weakness, Slowness and Mining Fatigue.</li>
 *   <li><b>Prayer regeneration potion</b>: {@link PrayerRegenerationEffect} for {@link #REGENERATION_TICKS} ticks,
 *       restoring one point every {@link PrayerRegenerationEffect#INTERVAL} ticks (20 points per dose).</li>
 * </ul>
 */
public final class PrayerPotions {
    public static final int DOSES = 4;
    public static final int REGENERATION_TICKS = 1200;
    /** Ticks to drink one dose, as for vanilla potions. */
    public static final int DRINK_TICKS = 32;

    /** The three potion families; {@code path} is the item id prefix, followed by {@code _<doses>}. */
    public enum Kind {
        PRAYER("prayer_potion", 7),
        SUPER_RESTORE("super_restore", 8),
        REGENERATION("prayer_regeneration_potion", 0);

        private final String path;
        private final int baseRestore;

        Kind(String path, int baseRestore) {
            this.path = path;
            this.baseRestore = baseRestore;
        }

        public String path() {
            return path;
        }

        /** Points restored at once by one dose at a Prayer level: {@code base + floor(level / 4)}, or 0 for regeneration. */
        public int restoreAmount(int level) {
            return baseRestore == 0 ? 0 : baseRestore + PrayerRules.clampLevel(level) / 4;
        }
    }

    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(WildycraftMod.MOD_ID, Registries.ITEM);
    private static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(WildycraftMod.MOD_ID, Registries.MOB_EFFECT);
    private static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS =
            DeferredRegister.create(WildycraftMod.MOD_ID, Registries.RECIPE_SERIALIZER);

    public static final RegistrySupplier<MobEffect> PRAYER_REGENERATION = EFFECTS.register("prayer_regeneration",
            PrayerRegenerationEffect::new);
    public static final RegistrySupplier<RecipeSerializer<?>> DECANTING = SERIALIZERS.register("potion_decanting",
            () -> PotionDecantingRecipe.SERIALIZER);

    /** Items by kind, index {@code doses - 1}. */
    private static final List<RegistrySupplier<Item>> PRAYER = doses(Kind.PRAYER);
    private static final List<RegistrySupplier<Item>> SUPER_RESTORE = doses(Kind.SUPER_RESTORE);
    private static final List<RegistrySupplier<Item>> REGENERATION = doses(Kind.REGENERATION);

    private PrayerPotions() {
    }

    private static List<RegistrySupplier<Item>> doses(Kind kind) {
        return List.of(potion(kind, 1), potion(kind, 2), potion(kind, 3), potion(kind, 4));
    }

    private static RegistrySupplier<Item> potion(Kind kind, int doses) {
        String name = kind.path() + "_" + doses;
        return ITEMS.register(name, () -> new PrayerPotionItem(kind, doses, properties(name)));
    }

    private static Item.Properties properties(String name) {
        //? if >=26.1 {
        return new Item.Properties().setId(ResourceKey.create(Registries.ITEM, WildycraftMod.id(name))).stacksTo(1)
                .component(DataComponents.CONSUMABLE, Consumables.defaultDrink().build());
        //?} else {
        /*return new Item.Properties().stacksTo(1);
        *///?}
    }

    public static void register() {
        EFFECTS.register();
        ITEMS.register();
        SERIALIZERS.register();
        for (Kind kind : Kind.values()) {
            for (int doses = DOSES; doses >= 1; doses--) {
                RegistrySupplier<Item> item = byKind(kind).get(doses - 1);
                CreativeTabRegistry.appendStack(CreativeModeTabs.FOOD_AND_DRINKS, () -> new ItemStack(item.get()));
            }
        }
    }

    private static List<RegistrySupplier<Item>> byKind(Kind kind) {
        return switch (kind) {
            case PRAYER -> PRAYER;
            case SUPER_RESTORE -> SUPER_RESTORE;
            case REGENERATION -> REGENERATION;
        };
    }

    /** The potion item of a kind with 1-4 doses. */
    public static Item item(Kind kind, int doses) {
        if (doses < 1 || doses > DOSES) {
            throw new IllegalArgumentException("Prayer potions have 1-" + DOSES + " doses, not " + doses);
        }
        return byKind(kind).get(doses - 1).get();
    }

    /** What is left after drinking one dose: the next lower dose, or a glass bottle after the last. */
    public static ItemStack afterDrinking(Kind kind, int doses) {
        return doses <= 1 ? new ItemStack(Items.GLASS_BOTTLE) : new ItemStack(item(kind, doses - 1));
    }

    /** Applies one dose of a kind to a player on the server. */
    public static void drink(ServerPlayer player, Kind kind) {
        PrayerData data = PrayerService.data(player);
        switch (kind) {
            case PRAYER -> PrayerService.restorePoints(player, kind.restoreAmount(data.level()));
            case SUPER_RESTORE -> {
                PrayerService.restorePoints(player, kind.restoreAmount(data.level()));
                cureHarmfulEffects(player);
            }
            case REGENERATION -> {
                //? if >=1.21 {
                player.addEffect(new MobEffectInstance(BuiltInRegistries.MOB_EFFECT.wrapAsHolder(PRAYER_REGENERATION.get()),
                        REGENERATION_TICKS));
                //?} else {
                /*player.addEffect(new MobEffectInstance(PRAYER_REGENERATION.get(), REGENERATION_TICKS));
                *///?}
            }
        }
    }

    /** Most effects cured by one dose; a player cannot realistically carry more at once. */
    private static final int MAX_CURED_EFFECTS = 64;

    /** Removes every active effect the game files under {@link MobEffectCategory#HARMFUL}. Add exceptions here. */
    private static void cureHarmfulEffects(ServerPlayer player) {
        List<MobEffectInstance> active = new ArrayList<>(player.getActiveEffects());
        int limit = Math.min(active.size(), MAX_CURED_EFFECTS);
        for (int i = 0; i < limit; i++) {
            //? if >=1.21 {
            var effect = active.get(i).getEffect();
            MobEffect type = effect.value();
            //?} else {
            /*MobEffect effect = active.get(i).getEffect();
            MobEffect type = effect;
            *///?}
            if (type.getCategory() == MobEffectCategory.HARMFUL) {
                player.removeEffect(effect);
            }
        }
    }
}
