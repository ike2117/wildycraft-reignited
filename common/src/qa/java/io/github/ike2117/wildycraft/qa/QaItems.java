package io.github.ike2117.wildycraft.qa;

import io.github.ike2117.wildycraft.WildycraftMod;
import java.util.List;
import java.util.Optional;
//? if >=1.21 {
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
//?}
import net.minecraft.core.registries.BuiltInRegistries;
//? if >=1.21 {
import net.minecraft.resources.ResourceKey;
//?}
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
//? if <1.21 {
/*import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.inventory.TransientCraftingContainer;
*///?}
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
//? if >=1.21 {
import net.minecraft.world.item.crafting.CraftingInput;
//?}
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.block.Block;

/** Items by id, and what the versions do differently in reading, enchanting and crafting them. Server thread only. */
final class QaItems {
    private QaItems() {
    }

    static Item item(String path) {
        QaContext.check(BuiltInRegistries.ITEM.containsKey(WildycraftMod.id(path)), "no item wildycraft:" + path);
        //? if >=26.1 {
        return BuiltInRegistries.ITEM.getValue(WildycraftMod.id(path));
        //?} else {
        /*return BuiltInRegistries.ITEM.get(WildycraftMod.id(path));
        *///?}
    }

    static ItemStack stack(String path) {
        return new ItemStack(item(path));
    }

    /** Count and id only, such as "9 wildycraft:rune_bar". */
    static String label(ItemStack stack) {
        return stack.getCount() + " " + QaContext.id(stack);
    }

    static Block block(String path) {
        QaContext.check(BuiltInRegistries.BLOCK.containsKey(WildycraftMod.id(path)), "no block wildycraft:" + path);
        //? if >=26.1 {
        return BuiltInRegistries.BLOCK.getValue(WildycraftMod.id(path));
        //?} else {
        /*return BuiltInRegistries.BLOCK.get(WildycraftMod.id(path));
        *///?}
    }

    /** The sum of what an item's own modifiers add to an attribute in a slot, whatever their operation. */
    //? if >=1.21 {
    static double modifier(ItemStack stack, EquipmentSlot slot, Holder<Attribute> attribute) {
        double[] sum = new double[1];
        stack.forEachModifier(slot, (key, modifier) -> sum[0] += key.equals(attribute) ? modifier.amount() : 0.0);
        return sum[0];
    }
    //?} else {
    /*static double modifier(ItemStack stack, EquipmentSlot slot, Attribute attribute) {
        return stack.getAttributeModifiers(slot).get(attribute).stream().mapToDouble(AttributeModifier::getAmount).sum();
    }
    *///?}

    static int enchantability(ItemStack stack) {
        //? if >=26.1 {
        var enchantable = stack.get(DataComponents.ENCHANTABLE);
        return enchantable == null ? 0 : enchantable.value();
        //?} else {
        /*return stack.getItem().getEnchantmentValue();
        *///?}
    }

    //? if >=1.21 {
    static ItemStack enchant(QaContext q, ItemStack stack, ResourceKey<Enchantment> enchantment, int level) {
        stack.enchant(PrayerItemTests.enchantment(q, enchantment), level);
        return stack;
    }

    static int level(QaContext q, ItemStack stack, ResourceKey<Enchantment> enchantment) {
        return EnchantmentHelper.getItemEnchantmentLevel(PrayerItemTests.enchantment(q, enchantment), stack);
    }
    //?} else {
    /*static ItemStack enchant(QaContext q, ItemStack stack, Enchantment enchantment, int level) {
        stack.enchant(enchantment, level);
        return stack;
    }

    static int level(QaContext q, ItemStack stack, Enchantment enchantment) {
        return EnchantmentHelper.getItemEnchantmentLevel(enchantment, stack);
    }
    *///?}

    /** What an anvil makes of a damaged copy of an item and something else; empty if it refuses. */
    static ItemStack anvil(QaContext q, ItemStack damaged, ItemStack addition) {
        AnvilMenu anvil = new AnvilMenu(0, q.player().getInventory());
        anvil.getSlot(0).set(damaged.copy());
        anvil.getSlot(1).set(addition.copy());
        return anvil.getSlot(2).getItem().copy();
    }

    /** What a crafting grid makes; empty if nothing. */
    static ItemStack craft(QaContext q, int width, int height, List<ItemStack> grid) {
        QaContext.equal(grid.size(), width * height, "grid size");
        //? if >=1.21 {
        CraftingInput input = CraftingInput.of(width, height, grid);
        var recipe = q.level().getServer().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, q.level());
        //?} else {
        /*TransientCraftingContainer input = new TransientCraftingContainer(q.player().inventoryMenu, width, height);
        for (int i = 0; i < grid.size(); i++) {
            input.setItem(i, grid.get(i));
        }
        var recipe = q.level().getServer().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, q.level());
        *///?}
        if (recipe.isEmpty()) {
            return ItemStack.EMPTY;
        }
        //? if >=26.1 {
        return recipe.get().value().assemble(input);
        //?} elif >=1.21 {
        /*return recipe.get().value().assemble(input, q.level().registryAccess());
        *///?} else {
        /*return recipe.get().assemble(input, q.level().registryAccess());
        *///?}
    }

    /** The paths of all of the mod's recipes. */
    static List<String> recipes(QaContext q) {
        return q.level().getServer().getRecipeManager().getRecipes().stream()
                //? if >=26.1 {
                .map(recipe -> recipe.id().identifier())
                //?} elif >=1.21 {
                /*.map(recipe -> recipe.id())
                *///?} else {
                /*.map(recipe -> recipe.getId())
                *///?}
                .filter(id -> id.getNamespace().equals(WildycraftMod.MOD_ID))
                .map(id -> id.getPath()).sorted().toList();
    }

    /** The mod's items whose paths contain a text. */
    static Optional<String> anyNamed(String text) {
        return BuiltInRegistries.ITEM.keySet().stream().filter(id -> id.getNamespace().equals(WildycraftMod.MOD_ID))
                .map(id -> id.getPath()).filter(path -> path.contains(text)).findFirst();
    }
}
