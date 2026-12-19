package io.github.ike2117.wildycraft.client;

import io.github.ike2117.wildycraft.block.EncounterData;
import static io.github.ike2117.wildycraft.item.MonsterExamineBookItem.*;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

public final class MonsterExamineScreen extends Screen {
    private final ListTag pages, monsters;
    private int page, left, top;
    private Button previous, next;
    private LivingEntity model;
    private Component contents;

    public MonsterExamineScreen(ItemStack stack) {
        super(stack.getHoverName());
        var data = EncounterData.customData(stack);
        pages = list(data, "pages");
        monsters = list(data, "monsters");
    }

    @Override
    protected void init() {
        left = (width - 192) / 2;
        top = (height - 192) / 2;
        previous = addRenderableWidget(Button.builder(Component.literal("<"), b -> show(page - 1))
                .bounds(left + 36, top + 151, 20, 16).build());
        next = addRenderableWidget(Button.builder(Component.literal(">"), b -> show(page + 1))
                .bounds(left + 130, top + 151, 20, 16).build());
        show(page);
    }

    private void show(int number) {
        page = number;
        previous.visible = page > 0;
        next.visible = page + 1 < pages.size();
        int index = pages.size() - page - 1;
        contents = Component.literal(text(pages, index));
        String id = text(monsters, index);
        model = id.isEmpty() ? null : EncounterData.type(id).map(type -> EncounterData.create(type, minecraft.level))
                .filter(LivingEntity.class::isInstance).map(LivingEntity.class::cast).orElse(null);
    }

    private int scale() {
        return (int) (34 / Math.max(0.5F, Math.max(model.getBbHeight(), model.getBbWidth())));
    }

    private String indicator() {
        return "Page " + (page + 1) + " of " + pages.size();
    }

    //? if >=26.1 {
    @Override
    public void extractBackground(net.minecraft.client.gui.GuiGraphicsExtractor graphics, int x, int y, float tick) {
        super.extractBackground(graphics, x, y, tick);
        graphics.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED,
                net.minecraft.resources.Identifier.withDefaultNamespace("textures/gui/book.png"), left, top, 0F, 0F, 192, 192, 256, 256);
        graphics.text(font, indicator(), left + 38, top + 20, 0xFF302010, false);
        int row = top + 33;
        for (var line : font.split(contents, 116)) {
            graphics.text(font, line, left + 38, row, 0xFF302010, false);
            row += 9;
        }
        if (model != null) InventoryScreen.extractEntityInInventoryFollowsMouse(graphics, left + 59, top + 113,
                left + 130, top + 157, scale(), 0.0625F, x, y, model);
    }
    //?} else {
    /*@Override
    public void render(net.minecraft.client.gui.GuiGraphics graphics, int x, int y, float tick) {
        //? if >=1.21 {
        var texture = net.minecraft.resources.ResourceLocation.withDefaultNamespace("textures/gui/book.png");
        //?} else {
        /^var texture = new net.minecraft.resources.ResourceLocation("textures/gui/book.png");
        ^///?}
        graphics.blit(texture, left, top, 0, 0, 192, 192);
        graphics.drawString(font, indicator(), left + 38, top + 20, 0x302010, false);
        int row = top + 33;
        for (var line : font.split(contents, 116)) {
            graphics.drawString(font, line, left + 38, row, 0x302010, false);
            row += 9;
        }
        if (model != null) {
            //? if >=1.21 {
            InventoryScreen.renderEntityInInventoryFollowsMouse(graphics, left + 59, top + 113,
                    left + 130, top + 157, scale(), 0.0625F, x, y, model);
            //?} else {
            /^InventoryScreen.renderEntityInInventoryFollowsMouse(graphics, left + 94, top + 155, scale(),
                    left + 94 - x, top + 130 - y, model);
            ^///?}
        }
        super.render(graphics, x, y, tick);
    }
    *///?}
}
