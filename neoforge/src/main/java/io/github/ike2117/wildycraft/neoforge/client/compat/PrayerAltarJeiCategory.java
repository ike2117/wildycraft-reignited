package io.github.ike2117.wildycraft.neoforge.client.compat;

import io.github.ike2117.wildycraft.WildycraftMod;
import io.github.ike2117.wildycraft.client.prayer.PrayerGui;
import io.github.ike2117.wildycraft.compat.PrayerAltarOffering;
import io.github.ike2117.wildycraft.prayer.PrayerContent;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.category.IRecipeCategory;
//? if >=26.1 {
import mezz.jei.api.recipe.types.IRecipeType;
//?} else {
/*import mezz.jei.api.recipe.RecipeType;
*///?}
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** JEI recipe category displaying Prayer Altar XP multipliers for every offerable bone and item. */
final class PrayerAltarJeiCategory implements IRecipeCategory<PrayerAltarOffering> {
    //? if >=26.1 {
    static final IRecipeType<PrayerAltarOffering> TYPE =
            IRecipeType.create(WildycraftMod.id("prayer_altar_offering"), PrayerAltarOffering.class);
    //?} else {
    /*static final RecipeType<PrayerAltarOffering> TYPE =
            RecipeType.create(WildycraftMod.MOD_ID, "prayer_altar_offering", PrayerAltarOffering.class);
    *///?}

    // Wide enough for the longest line, Boss Remains at a Gilded altar.
    private static final int WIDTH = 176;
    private static final int HEIGHT = 64;
    private static final int MARGIN = 5;
    private static final int BASE_X = 28;
    // Its own dark panel, so that the text can be read on any theme.
    private static final int COLOR_BORDER = 0xFF1B1B1B;
    private static final int COLOR_PANEL = 0xFF313131;
    private static final int COLOR_BASE = 0xFFE0E0E0;
    private static final int COLOR_OAK = 0xFFD9AE78;
    private static final int COLOR_GILDED = 0xFFFFD75E;
    private static final int COLOR_DARK = 0xFFD0A5EE;

    private final Component oakLabel = PrayerAltarOffering.oakLabel();
    private final Component gildedLabel = PrayerAltarOffering.gildedLabel();
    private final Component darkLabel = PrayerAltarOffering.darkLabel();
    private final Component title;
    private final IDrawable icon;

    PrayerAltarJeiCategory(IGuiHelper guiHelper) {
        this.title = Component.translatable("jei.wildycraft.category.prayer_altar");
        this.icon = guiHelper.createDrawableItemStack(new ItemStack(PrayerContent.gildedAltar()));
    }

    //? if >=26.1 {
    @Override
    public IRecipeType<PrayerAltarOffering> getRecipeType() {
        return TYPE;
    }
    //?} else {
    /*@Override
    public RecipeType<PrayerAltarOffering> getRecipeType() {
        return TYPE;
    }
    *///?}

    @Override
    public Component getTitle() {
        return title;
    }

    @Override
    public int getWidth() {
        return WIDTH;
    }

    @Override
    public int getHeight() {
        return HEIGHT;
    }

    @Override
    public IDrawable getIcon() {
        return icon;
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, PrayerAltarOffering recipe, IFocusGroup focuses) {
        //? if >=26.1 {
        builder.addInputSlot(6, 5)
                .setStandardSlotBackground()
                .add(recipe.offering());
        //?} else {
        /*builder.addInputSlot(6, 5)
                .setStandardSlotBackground()
                .addItemStack(recipe.offering());
        *///?}
    }

    @Override
    public void draw(PrayerAltarOffering recipe, IRecipeSlotsView recipeSlotsView, GuiGraphicsExtractor graphics,
            double mouseX, double mouseY) {
        Font font = Minecraft.getInstance().font;
        graphics.fill(0, 0, WIDTH, HEIGHT, COLOR_BORDER);
        graphics.fill(1, 1, WIDTH - 1, HEIGHT - 1, COLOR_PANEL);
        PrayerGui.text(graphics, font, recipe.baseLine(), BASE_X, 9, COLOR_BASE, false);
        row(graphics, font, oakLabel, recipe.oakXp(), 27, COLOR_OAK);
        row(graphics, font, gildedLabel, recipe.gildedXp(), 39, COLOR_GILDED);
        row(graphics, font, darkLabel, recipe.darkXp(), 51, COLOR_DARK);
    }

    /** An altar on the left, and what it gives on the right. */
    private static void row(GuiGraphicsExtractor graphics, Font font, Component label, Component xp, int y, int color) {
        PrayerGui.text(graphics, font, label, MARGIN, y, color, false);
        PrayerGui.text(graphics, font, xp, WIDTH - MARGIN - font.width(xp), y, color, false);
    }
}
