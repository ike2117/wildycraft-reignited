package wildycraft.qa;

import io.github.ike2117.wildycraft.item.BaitedFishingRodItem;
import io.github.ike2117.wildycraft.item.ChinchompaItem;
import io.github.ike2117.wildycraft.item.HealingFoodItem;
import io.github.ike2117.wildycraft.item.MagicShortBowItem;
import io.github.ike2117.wildycraft.item.WildyPotionItem;
import io.github.ike2117.wildycraft.item.ZamorakianSpearItem;
import io.github.ike2117.wildycraft.item.ZaryteBowItem;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.DispenserBlock;

/** Verifies M5 item, mob effect, entity type, and dispenser registrations on the packaged dedicated server. */
final class FoodRangedChecks {
    private FoodRangedChecks() {
    }

    static void run(Checks checks) {
        // [id, nutrition, saturation modifier, stack size, always edible, heal]
        Object[][] foods = {
                {"raw_ugthanki_meat", 3, 2.0F, 64, false}, {"ugthanki_kebab", 8, 8.0F, 64, false}, {"scorpion_meat", 5, 5.0F, 64, false},
                {"raw_herring", 1, 1.0F, 64, false}, {"cooked_herring", 2, 2.0F, 16, true}, {"raw_pike", 1, 1.0F, 64, false},
                {"cooked_pike", 4, 4.0F, 16, true}, {"raw_cavefish", 2, 2.0F, 64, false}, {"cooked_cavefish", 6, 6.0F, 16, true},
                {"raw_yak", 2, 2.0F, 64, false}, {"cooked_yak", 8, 8.0F, 64, false}, {"raw_swordfish", 2, 2.0F, 64, false},
                {"cooked_swordfish", 4, 4.0F, 16, true}, {"spinach_roll", 1, 1.0F, 16, true},
        };
        for (Object[] f : foods) {
            ItemStack stack = Reloaded.stack("wildycraft:" + f[0]);
            FoodProperties food = stack.get(DataComponents.FOOD);
            int nutrition = (Integer) f[1];
            float saturation = nutrition * (Float) f[2] * 2.0F;
            checks.check(f[0] + " food " + nutrition + "/" + saturation + (((Boolean) f[4]) ? " always edible" : ""),
                    food != null && food.nutrition() == nutrition && food.saturation() == saturation && food.canAlwaysEat() == (Boolean) f[4],
                    food);
            checks.check(f[0] + " stacks to " + f[3], stack.getMaxStackSize() == (Integer) f[3], stack.getMaxStackSize());
            checks.check(f[0] + (((Boolean) f[4]) ? " is" : " is not") + " a healing food",
                    (stack.getItem() instanceof HealingFoodItem) == (Boolean) f[4], stack.getItem().getClass());
        }
        float[] heals = {2.0F, 4.0F, 20.0F, 14.0F, 2.0F};
        String[] healing = {"cooked_herring", "cooked_pike", "cooked_cavefish", "cooked_swordfish", "spinach_roll"};
        for (int i = 0; i < healing.length; i++) {
            Item item = Reloaded.item("wildycraft:" + healing[i]);
            float heal = item instanceof HealingFoodItem h ? h.healAmount() : -1.0F;
            checks.check(healing[i] + " heals " + heals[i], heal == heals[i], heal);
        }

        for (String potion : new String[]{"antipoison", "super_ranging_potion", "super_magic_potion"}) {
            ItemStack stack = Reloaded.stack("wildycraft:" + potion);
            checks.check(potion + " is a 4-dose WildyPotionItem", stack.getItem() instanceof WildyPotionItem
                    && stack.getMaxDamage() == 4 && stack.getMaxStackSize() == 1, stack.getMaxDamage() + "/" + stack.getMaxStackSize());
        }

        ItemStack rod = Reloaded.stack("wildycraft:baited_fishing_rod");
        checks.check("baited_fishing_rod is BaitedFishingRodItem, durability 64, enchantable 1",
                rod.getItem() instanceof BaitedFishingRodItem && rod.getMaxDamage() == 64
                        && rod.get(DataComponents.ENCHANTABLE) != null && rod.get(DataComponents.ENCHANTABLE).value() == 1,
                rod.getMaxDamage() + " " + rod.get(DataComponents.ENCHANTABLE));
        ItemStack shortBow = Reloaded.stack("wildycraft:magic_short_bow");
        checks.check("magic_short_bow is MagicShortBowItem, durability 384, enchantable 50",
                shortBow.getItem() instanceof MagicShortBowItem && shortBow.getMaxDamage() == 384
                        && shortBow.get(DataComponents.ENCHANTABLE) != null && shortBow.get(DataComponents.ENCHANTABLE).value() == 50,
                shortBow.getMaxDamage() + " " + shortBow.get(DataComponents.ENCHANTABLE));
        ItemStack zaryte = Reloaded.stack("wildycraft:zaryte_bow");
        checks.check("zaryte_bow is ZaryteBowItem, durability 7000, enchantable 50",
                zaryte.getItem() instanceof ZaryteBowItem && zaryte.getMaxDamage() == 7000
                        && zaryte.get(DataComponents.ENCHANTABLE) != null && zaryte.get(DataComponents.ENCHANTABLE).value() == 50,
                zaryte.getMaxDamage() + " " + zaryte.get(DataComponents.ENCHANTABLE));
        ItemStack chinchompa = Reloaded.stack("wildycraft:chinchompa");
        checks.check("chinchompa is ChinchompaItem stacking to 64",
                chinchompa.getItem() instanceof ChinchompaItem && chinchompa.getMaxStackSize() == 64, chinchompa.getMaxStackSize());
        checks.check("zamorakian_spear is ZamorakianSpearItem",
                Reloaded.item("wildycraft:zamorakian_spear") instanceof ZamorakianSpearItem, Reloaded.item("wildycraft:zamorakian_spear").getClass());

        Item runeArrow = Reloaded.item("wildycraft:rune_arrow");
        checks.check("dispenser behavior registered for rune_arrow", DispenserBlock.DISPENSER_REGISTRY.containsKey(runeArrow), "");

        String[][] effects = {{"antipoison", "BENEFICIAL"}, {"super_poison", "HARMFUL"}, {"range_boost", "BENEFICIAL"},
                {"magic_boost", "BENEFICIAL"}, {"fear", "HARMFUL"}, {"bravery", "BENEFICIAL"}};
        for (String[] e : effects) {
            MobEffect effect = BuiltInRegistries.MOB_EFFECT.getValue(Reloaded.id("wildycraft:" + e[0]));
            checks.check("mob effect wildycraft:" + e[0] + " is " + e[1],
                    effect != null && effect.getCategory() == MobEffectCategory.valueOf(e[1]), effect == null ? "missing" : effect.getCategory());
        }

        // [id, size, tracking range, update interval, saved]
        // Like the spell blasts, none is saved: a saved modded entity type has no data fixer and logs an error.
        Object[][] entities = {{"rune_arrow", 0.5F, 4, 20, false}, {"magic_arrow", 0.5F, 4, 20, false},
                {"chinchompa_projectile", 0.5F, 4, 20, false}, {"baited_fish_hook", 0.25F, 4, 5, false}};
        for (Object[] e : entities) {
            EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.getValue(Reloaded.id("wildycraft:" + e[0]));
            boolean ok = type != null && type.getWidth() == (Float) e[1] && type.getHeight() == (Float) e[1]
                    && type.clientTrackingRange() == (Integer) e[2] && type.updateInterval() == (Integer) e[3]
                    && type.canSerialize() == (Boolean) e[4];
            checks.check("entity type wildycraft:" + e[0] + " size " + e[1] + ", range " + e[2] + ", interval " + e[3]
                    + ((Boolean) e[4] ? ", saved" : ", not saved"), ok,
                    type == null ? "missing" : type.getWidth() + "x" + type.getHeight() + " " + type.clientTrackingRange() + " "
                            + type.updateInterval() + " " + type.canSerialize());
        }
    }
}
