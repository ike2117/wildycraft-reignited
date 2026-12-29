package io.github.ike2117.wildycraft.qa;

import io.github.ike2117.wildycraft.WildycraftMod;
import java.util.List;
import java.util.Optional;
//? if >=1.21 {
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
//?}
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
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
import net.minecraft.world.item.Items;
//? if >=1.21 {
import net.minecraft.world.item.crafting.CraftingInput;
//?}
//? if >=26.1 {
import net.minecraft.world.item.crafting.CraftingRecipe;
//?}
import net.minecraft.world.item.crafting.RecipeType;
//? if >=1.21 {
import net.minecraft.world.item.crafting.SingleRecipeInput;
//?} else {
/*import net.minecraft.world.SimpleContainer;
*///?}
//? if >=26.1 {
import net.minecraft.world.item.crafting.StonecutterRecipe;
//?}
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.block.Block;

/** Items by id, and what the versions do differently in reading, enchanting and crafting them. Server thread only. */
final class QaItems {
    private QaItems() {
    }

    static Item item(String path) {
        QaServerContext.check(BuiltInRegistries.ITEM.containsKey(WildycraftMod.id(path)), "no item wildycraft:" + path);
        //? if >=26.1 {
        return BuiltInRegistries.ITEM.getValue(WildycraftMod.id(path));
        //?} else {
        /*return BuiltInRegistries.ITEM.get(WildycraftMod.id(path));
        *///?}
    }

    static ItemStack stack(String path) {
        return new ItemStack(item(path));
    }

    /** One of vanilla's items. */
    static ItemStack vanilla(String path) {
        //? if >=26.1 {
        return new ItemStack(BuiltInRegistries.ITEM.getValue(QaServerCompat.key(Registries.ITEM, "minecraft", path)));
        //?} else {
        /*return new ItemStack(BuiltInRegistries.ITEM.get(QaServerCompat.key(Registries.ITEM, "minecraft", path)));
        *///?}
    }

    /** One of vanilla's blocks. */
    static Block vanillaBlock(String path) {
        //? if >=26.1 {
        return BuiltInRegistries.BLOCK.getValue(QaServerCompat.key(Registries.BLOCK, "minecraft", path));
        //?} else {
        /*return BuiltInRegistries.BLOCK.get(QaServerCompat.key(Registries.BLOCK, "minecraft", path));
        *///?}
    }

    /** The chain of hanging signs, which 26.1 calls an iron one. */
    static Item chain() {
        //? if >=26.1 {
        return Items.IRON_CHAIN;
        //?} else {
        /*return Items.CHAIN;
        *///?}
    }

    /** For how many ticks something burns in a furnace. The loaders decide it before 26.1, which this is not compiled against. */
    static int burnTime(QaServerContext q, ItemStack stack) {
        //? if >=26.1 {
        return q.level().fuelValues().burnDuration(stack);
        //?} else {
        /*try {
            //? if >=1.21 {
            /^Object time = ItemStack.class.getMethod("getBurnTime", RecipeType.class).invoke(stack, RecipeType.SMELTING);
            ^///?} else {
            Object time = Class.forName("net.minecraftforge.common.ForgeHooks").getMethod("getBurnTime", ItemStack.class, RecipeType.class)
                    .invoke(null, stack, RecipeType.SMELTING);
            //?}
            return (Integer) time;
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
        *///?}
    }

    /** What a furnace makes of something; empty if nothing. */
    static ItemStack smelt(QaServerContext q, ItemStack stack) {
        //? if >=1.21 {
        SingleRecipeInput input = new SingleRecipeInput(stack);
        //?} else {
        /*SimpleContainer input = new SimpleContainer(stack);
        *///?}
        var recipe = q.level().getServer().getRecipeManager().getRecipeFor(RecipeType.SMELTING, input, q.level());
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

    /** Everything that a stonecutter makes of something. */
    static List<ItemStack> carve(QaServerContext q, ItemStack stack) {
        //? if >=1.21 {
        SingleRecipeInput input = new SingleRecipeInput(stack);
        //?} else {
        /*SimpleContainer input = new SimpleContainer(stack);
        *///?}
        //? if >=26.1 {
        return q.level().getServer().getRecipeManager().getRecipes().stream().map(recipe -> recipe.value())
                .filter(StonecutterRecipe.class::isInstance).map(StonecutterRecipe.class::cast)
                .filter(recipe -> recipe.matches(input, q.level())).map(recipe -> recipe.assemble(input)).toList();
        //?} elif >=1.21 {
        /*return q.level().getServer().getRecipeManager().getRecipesFor(RecipeType.STONECUTTING, input, q.level()).stream()
                .map(recipe -> recipe.value().assemble(input, q.level().registryAccess())).toList();
        *///?} else {
        /*return q.level().getServer().getRecipeManager().getRecipesFor(RecipeType.STONECUTTING, input, q.level()).stream()
                .map(recipe -> recipe.assemble(input, q.level().registryAccess())).toList();
        *///?}
    }

    /** Whether the player's recipe book has one of the mod's recipes. */
    static boolean knows(QaServerContext q, String recipe) {
        //? if >=26.1 {
        return q.player().getRecipeBook().contains(ResourceKey.create(Registries.RECIPE, WildycraftMod.id(recipe)));
        //?} else {
        /*return q.player().getRecipeBook().contains(WildycraftMod.id(recipe));
        *///?}
    }

    /** Count and id only, such as "9 wildycraft:rune_bar". */
    static String label(ItemStack stack) {
        return stack.getCount() + " " + QaServerContext.id(stack);
    }

    static Block block(String path) {
        QaServerContext.check(BuiltInRegistries.BLOCK.containsKey(WildycraftMod.id(path)), "no block wildycraft:" + path);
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
    static ItemStack enchant(QaServerContext q, ItemStack stack, ResourceKey<Enchantment> enchantment, int level) {
        stack.enchant(enchantment(q, enchantment), level);
        return stack;
    }

    static int level(QaServerContext q, ItemStack stack, ResourceKey<Enchantment> enchantment) {
        return EnchantmentHelper.getItemEnchantmentLevel(enchantment(q, enchantment), stack);
    }

    private static Holder<Enchantment> enchantment(QaServerContext q, ResourceKey<Enchantment> key) {
        return q.level().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(key);
    }
    //?} else {
    /*static ItemStack enchant(QaServerContext q, ItemStack stack, Enchantment enchantment, int level) {
        stack.enchant(enchantment, level);
        return stack;
    }

    static int level(QaServerContext q, ItemStack stack, Enchantment enchantment) {
        return EnchantmentHelper.getItemEnchantmentLevel(enchantment, stack);
    }
    *///?}

    /** What an anvil makes of a damaged copy of an item and something else; empty if it refuses. */
    static ItemStack anvil(QaServerContext q, ItemStack damaged, ItemStack addition) {
        AnvilMenu anvil = new AnvilMenu(0, q.player().getInventory());
        anvil.getSlot(0).set(damaged.copy());
        anvil.getSlot(1).set(addition.copy());
        return anvil.getSlot(2).getItem().copy();
    }

    /** What a crafting grid makes; empty if nothing. */
    static ItemStack craft(QaServerContext q, int width, int height, List<ItemStack> grid) {
        QaServerContext.equal(grid.size(), width * height, "grid size");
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

    /** What every recipe makes that takes a crafting grid, of which there should not be more than one. */
    static List<ItemStack> craftAll(QaServerContext q, int width, int height, List<ItemStack> grid) {
        //? if >=1.21 {
        CraftingInput input = CraftingInput.of(width, height, grid);
        //?} else {
        /*TransientCraftingContainer input = new TransientCraftingContainer(q.player().inventoryMenu, width, height);
        for (int i = 0; i < grid.size(); i++) {
            input.setItem(i, grid.get(i));
        }
        *///?}
        //? if >=26.1 {
        return q.level().getServer().getRecipeManager().getRecipes().stream().map(recipe -> recipe.value())
                .filter(CraftingRecipe.class::isInstance).map(CraftingRecipe.class::cast)
                .filter(recipe -> recipe.matches(input, q.level())).map(recipe -> recipe.assemble(input)).toList();
        //?} elif >=1.21 {
        /*return q.level().getServer().getRecipeManager().getRecipesFor(RecipeType.CRAFTING, input, q.level()).stream()
                .map(recipe -> recipe.value().assemble(input, q.level().registryAccess())).toList();
        *///?} else {
        /*return q.level().getServer().getRecipeManager().getRecipesFor(RecipeType.CRAFTING, input, q.level()).stream()
                .map(recipe -> recipe.assemble(input, q.level().registryAccess())).toList();
        *///?}
    }

    /** The paths of all of the mod's recipes. */
    static List<String> recipes(QaServerContext q) {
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
