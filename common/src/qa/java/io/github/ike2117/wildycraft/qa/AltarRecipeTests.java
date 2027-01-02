package io.github.ike2117.wildycraft.qa;

import io.github.ike2117.wildycraft.WildycraftMod;
import io.github.ike2117.wildycraft.crafting.OtherPlanksRecipe;
import io.github.ike2117.wildycraft.prayer.OtherPlanksAltarRecipe;
import io.github.ike2117.wildycraft.world.block.OtherPlanksStarWindowRecipe;
import io.github.ike2117.wildycraft.world.block.OtherPlanksTimberedPlasterRecipe;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
//? if >=26.1 {
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
//?}
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
//? if >=1.21 {
import net.minecraft.world.item.crafting.CraftingInput;
//?} else {
/*import net.minecraft.world.inventory.TransientCraftingContainer;
*///?}
import net.minecraft.world.item.crafting.CraftingRecipe;
//? if >=1.21 {
import net.minecraft.world.item.crafting.RecipeHolder;
//?} else {
/*import net.minecraft.world.item.crafting.Recipe;
*///?}
import net.minecraft.world.item.crafting.RecipeManager;
//? if >=26.1 {
import net.minecraft.world.item.crafting.RecipeMap;
//?}
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

/** The recipes that make things of oak of planks that nothing else makes them of, beside what other mods may do. */
final class AltarRecipeTests {
    private static final int SIDE = 3;
    private static final int MOST_ASKED = 50;

    private AltarRecipeTests() {
    }

    //? if >=1.21 {
    private static CraftingInput mixed(QaContext q, List<ItemStack> grid) {
        return CraftingInput.of(SIDE, SIDE, grid);
    }
    //?} else {
    /*private static TransientCraftingContainer mixed(QaContext q, List<ItemStack> grid) {
        TransientCraftingContainer input = new TransientCraftingContainer(q.player().inventoryMenu, SIDE, SIDE);
        for (int slot = 0; slot < grid.size(); slot++) {
            input.setItem(slot, grid.get(slot));
        }
        return input;
    }
    *///?}

    private static List<ItemStack> altar() {
        ItemStack gold = new ItemStack(Items.GOLD_INGOT);
        ItemStack willow = QaItems.stack("willow_planks");
        ItemStack oak = new ItemStack(Items.OAK_PLANKS);
        return List.of(gold, QaItems.vanilla("white_wool"), gold, willow, new ItemStack(Items.BONE_BLOCK), oak, oak, willow, oak);
    }

    private static List<ItemStack> plaster() {
        ItemStack stick = new ItemStack(Items.STICK);
        ItemStack willow = QaItems.stack("willow_planks");
        ItemStack oak = new ItemStack(Items.OAK_PLANKS);
        return List.of(willow, stick, oak, stick, new ItemStack(Items.CALCITE), stick, oak, stick, willow);
    }

    private static List<ItemStack> window() {
        ItemStack blue = QaItems.vanilla("blue_stained_glass_pane");
        ItemStack willow = QaItems.stack("willow_planks");
        ItemStack oak = new ItemStack(Items.OAK_PLANKS);
        return List.of(willow, blue, oak, blue, QaItems.vanilla("yellow_stained_glass_pane"), blue, oak, blue, willow);
    }

    /** Every crafting recipe of the server. */
    private static List<CraftingRecipe> all(QaContext q) {
        RecipeManager manager = q.level().getServer().getRecipeManager();
        //? if >=1.21 {
        return manager.getRecipes().stream().map(RecipeHolder::value).filter(CraftingRecipe.class::isInstance).map(CraftingRecipe.class::cast).toList();
        //?} else {
        /*return manager.getRecipes().stream().filter(CraftingRecipe.class::isInstance).map(CraftingRecipe.class::cast).toList();
        *///?}
    }

    static void other(QaContext q) {
        other(q, OtherPlanksAltarRecipe.class, altar(), "1 wildycraft:oak_prayer_altar");
        other(q, OtherPlanksTimberedPlasterRecipe.class, plaster(), "4 wildycraft:oak_timbered_plaster");
        other(q, OtherPlanksStarWindowRecipe.class, window(), "4 wildycraft:oak_star_window");
    }

    /** It says no where the recipes are not known, and never asks a recipe of another mod that asks all recipes itself. */
    private static void other(QaContext q, Class<? extends OtherPlanksRecipe> kind, List<ItemStack> grid, String wanted) {
        CraftingRecipe ours = q.server(() -> all(q).stream().filter(kind::isInstance).findFirst().orElseThrow());
        q.server(() -> {
            QaContext.check(ours.matches(mixed(q, grid), q.level()), "mixed planks do not make " + wanted);
            QaContext.check(!ours.matches(mixed(q, grid), null), "mixed planks make " + wanted + " in no world");
        });
        //? if >=26.1 {
        q.client(() -> {
            QaContext.check(!ours.matches(CraftingInput.of(SIDE, SIDE, grid), q.mc.level), "a client makes up " + wanted);
            return null;
        });
        //?}
        q.server(() -> {
            AtomicInteger asked = new AtomicInteger();
            Runnable restore = add(q, like(q, asked));
            try {
                List<String> made = QaItems.craftAll(q, SIDE, SIDE, grid).stream().map(QaItems::label).toList();
                QaContext.equal(made, List.of(wanted), "what mixed planks make beside a recipe that asks all others");
                QaContext.check(asked.get() > 0, "the recipe that asks all others is not in use");
            } finally {
                restore.run();
            }
        });
    }

    /** A recipe of another mod that is as polite as ours: it only takes what no other recipe does. Here, that is nothing. */
    private static CraftingRecipe like(QaContext q, AtomicInteger asked) {
        InvocationHandler does = (self, method, arguments) -> switch (method.getName()) {
            case "matches" -> {
                QaContext.check(asked.incrementAndGet() < MOST_ASKED, "two recipes ask each other forever");
                yield all(q).stream().filter(recipe -> recipe != self).noneMatch(recipe -> matches(recipe, arguments));
            }
            case "getType" -> RecipeType.CRAFTING;
            case "getId" -> WildycraftMod.id("polite");
            case "equals" -> self == arguments[0];
            case "hashCode" -> System.identityHashCode(self);
            case "assemble", "getResultItem" -> new ItemStack(Items.DIRT);
            default -> InvocationHandler.invokeDefault(self, method, arguments);
        };
        return (CraftingRecipe) Proxy.newProxyInstance(AltarRecipeTests.class.getClassLoader(), new Class<?>[] {CraftingRecipe.class}, does);
    }

    private static boolean matches(CraftingRecipe recipe, Object[] arguments) {
        //? if >=1.21 {
        return recipe.matches((CraftingInput) arguments[0], (Level) arguments[1]);
        //?} else {
        /*return recipe.matches((TransientCraftingContainer) arguments[0], (Level) arguments[1]);
        *///?}
    }

    /** Adds a recipe to the server's until what this returns is run. */
    private static Runnable add(QaContext q, CraftingRecipe recipe) {
        RecipeManager manager = q.level().getServer().getRecipeManager();
        //? if >=26.1 {
        List<RecipeHolder<?>> before = List.copyOf(manager.getRecipes());
        List<RecipeHolder<?>> more = new ArrayList<>(before);
        more.add(new RecipeHolder<>(ResourceKey.create(Registries.RECIPE, WildycraftMod.id("polite")), recipe));
        replace(manager, more);
        return () -> replace(manager, before);
        //?} elif >=1.21 {
        /*List<RecipeHolder<?>> before = List.copyOf(manager.getRecipes());
        List<RecipeHolder<?>> more = new ArrayList<>(before);
        more.add(new RecipeHolder<>(WildycraftMod.id("polite"), recipe));
        manager.replaceRecipes(more);
        return () -> manager.replaceRecipes(before);
        *///?} else {
        /*List<Recipe<?>> before = List.copyOf(manager.getRecipes());
        List<Recipe<?>> more = new ArrayList<>(before);
        more.add(recipe);
        manager.replaceRecipes(more);
        return () -> manager.replaceRecipes(before);
        *///?}
    }

    //? if >=26.1 {
    private static void replace(RecipeManager manager, List<RecipeHolder<?>> recipes) {
        try {
            QaReflect.set(manager, "recipes", RecipeMap.create(recipes));
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }
    //?}
}
