package io.github.ike2117.wildycraft.client.prayer;

import io.github.ike2117.wildycraft.prayer.PrayerBonus;
import io.github.ike2117.wildycraft.prayer.PrayerData;
import io.github.ike2117.wildycraft.prayer.PrayerRules;
import io.github.ike2117.wildycraft.prayer.PrayerSlot;
import io.github.ike2117.wildycraft.prayer.PrayerXp;
import io.github.ike2117.wildycraft.prayer.net.PrayerActionPayload;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
//? if >=26.1 {
import net.minecraft.client.input.MouseButtonEvent;
//?}
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

/**
 * The two-page prayer book. The left page holds the level, points, XP and the 4x4 prayer grid; the right page holds
 * the five preset tabs, the preset's name, a summary of its prayers, drain and duration, and the activate and clear
 * buttons. Every edit is sent to the server, which sanitizes it and syncs back; the screen also applies the same
 * rules locally so clicks feel immediate.
 */
public final class PrayerBookScreen extends Screen {
    public static final int WIDTH = 288;
    public static final int HEIGHT = 180;
    private static final int CELL = 26;
    private static final int CELL_GAP = 3;
    private static final int GRID_X = 18;
    private static final int GRID_Y = 52;
    private static final int RIGHT_X = 154;
    private static final int PAGE_WIDTH = 118;
    private static final int TAB_W = 22;
    private static final int TAB_H = 16;
    private static final int TAB_Y = 12;
    private static final int SUMMARY_LINES = 6;
    private static final int INK = 0xFF3B2A1A;
    private static final int INK_SOFT = 0xFF6E5A40;
    private static final int TEAL = 0xFF1E6B6B;
    private static final int LOCKED_TINT = PrayerGui.white(0.35F);
    private static final String[] TAB_LABELS = {"1", "2", "3", "4", "5"};

    private final Screen parent;
    private int left;
    private int top;
    private int shownPreset = -1;
    private EditBox nameBox;
    private ParchmentButton toggleButton;
    private ParchmentButton clearButton;
    private final PageText text = new PageText();
    private final Component summaryTitle = Component.translatable("gui.wildycraft.prayer.summary");
    private final Component activateText = Component.translatable("gui.wildycraft.prayer.activate");
    private final Component deactivateText = Component.translatable("gui.wildycraft.prayer.deactivate");

    public PrayerBookScreen(Screen parent) {
        super(Component.translatable("gui.wildycraft.prayer.title"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        left = (width - WIDTH) / 2;
        top = (height - HEIGHT) / 2;
        nameBox = new EditBox(font, left + RIGHT_X + 4, top + 36, PAGE_WIDTH - 8, 12, Component.translatable("gui.wildycraft.prayer.name"));
        nameBox.setMaxLength(PrayerData.MAX_NAME_LENGTH);
        nameBox.setBordered(false);
        nameBox.setTextColor(INK);
        //? if >=1.21.2 {
        nameBox.setTextShadow(false);
        //?}
        nameBox.setResponder(this::onNameChanged);
        addRenderableWidget(nameBox);
        toggleButton = addRenderableWidget(new ParchmentButton(left + RIGHT_X, top + 154, 70, 16,
                activateText, this::toggleActive));
        clearButton = addRenderableWidget(new ParchmentButton(left + RIGHT_X + 74, top + 154, PAGE_WIDTH - 74, 16,
                Component.translatable("gui.wildycraft.prayer.clear"), this::clearPreset));
        shownPreset = -1;
        refreshFromData();
    }

    /** Keeps the widgets in step with synced data; the name box is only overwritten when the preset changes. */
    private void refreshFromData() {
        PrayerData data = ClientPrayer.data(minecraft);
        if (data == null) {
            return;
        }
        if (data.selectedPreset() != shownPreset) {
            shownPreset = data.selectedPreset();
            nameBox.setValue(data.presetName(shownPreset));
        }
        toggleButton.setMessage(data.active() ? deactivateText : activateText);
        toggleButton.active = data.bookEquipped();
        clearButton.active = data.bookEquipped() && data.presetMask(shownPreset) != 0;
    }

    @Override
    public void tick() {
        PrayerData data = ClientPrayer.data(minecraft);
        if (data == null || !data.bookEquipped()) {
            onClose();
            return;
        }
        refreshFromData();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }

    // ---- Actions ----

    private void onNameChanged(String name) {
        PrayerData data = ClientPrayer.data(minecraft);
        if (data == null || shownPreset < 0 || name.equals(data.presetName(shownPreset))) {
            return;
        }
        int mask = data.presetMask(shownPreset);
        data.setPreset(shownPreset, name, mask);
        ClientPrayer.send(PrayerActionPayload.update(shownPreset, name, mask));
    }

    private void toggleActive() {
        ClientPrayer.send(PrayerActionPayload.toggle());
    }

    private void clearPreset() {
        PrayerData data = ClientPrayer.data(minecraft);
        if (data == null || shownPreset < 0) {
            return;
        }
        data.setPreset(shownPreset, nameBox.getValue(), 0);
        ClientPrayer.send(PrayerActionPayload.update(shownPreset, nameBox.getValue(), 0));
    }

    /** A click on a grid cell: toggles that prayer with the shared conflict rules. Returns whether it hit a cell. */
    public boolean clickSlot(PrayerSlot slot) {
        PrayerData data = ClientPrayer.data(minecraft);
        if (data == null || shownPreset < 0 || slot.tier(data.level()) < 0) {
            return false;
        }
        int mask = PrayerRules.toggle(data.presetMask(shownPreset), slot, data.level());
        data.setPreset(shownPreset, nameBox.getValue(), mask);
        ClientPrayer.send(PrayerActionPayload.update(shownPreset, nameBox.getValue(), mask));
        return true;
    }

    /** A click on a preset tab: selects that preset (live if prayers are on). */
    public void clickTab(int index) {
        PrayerData data = ClientPrayer.data(minecraft);
        if (data == null || index == data.selectedPreset()) {
            return;
        }
        data.setSelectedPreset(index);
        ClientPrayer.send(PrayerActionPayload.select(index));
        refreshFromData();
    }

    //? if >=26.1 {
    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        return super.mouseClicked(event, doubleClick) || clickPage(event.x(), event.y(), event.button());
    }
    //?} else {
    /*@Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        return super.mouseClicked(mouseX, mouseY, button) || clickPage(mouseX, mouseY, button);
    }
    *///?}

    /** A click the widgets did not take: a grid cell or a preset tab. */
    private boolean clickPage(double mouseX, double mouseY, int button) {
        if (button != 0) {
            return false;
        }
        int slot = slotAt(mouseX, mouseY);
        if (slot >= 0 && clickSlot(PrayerSlot.byBit(slot))) {
            setFocused(null);
            playClick();
            return true;
        }
        int tab = tabAt(mouseX, mouseY);
        if (tab >= 0) {
            setFocused(null);
            clickTab(tab);
            playClick();
            return true;
        }
        return false;
    }

    private void playClick() {
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
    }

    /** The grid slot (0-15) under the mouse, or -1. */
    private int slotAt(double mouseX, double mouseY) {
        for (int bit = 0; bit < PrayerSlot.COUNT; bit++) {
            int x = cellX(bit);
            int y = cellY(bit);
            if (mouseX >= x && mouseX < x + CELL && mouseY >= y && mouseY < y + CELL) {
                return bit;
            }
        }
        return -1;
    }

    private int tabAt(double mouseX, double mouseY) {
        for (int i = 0; i < PrayerData.PRESETS; i++) {
            int x = tabX(i);
            if (mouseX >= x && mouseX < x + TAB_W && mouseY >= top + TAB_Y && mouseY < top + TAB_Y + TAB_H) {
                return i;
            }
        }
        return -1;
    }

    /** Screen position of a grid cell, for tests and input. */
    public int cellX(int bit) {
        return left + GRID_X + (bit % 4) * (CELL + CELL_GAP);
    }

    public int cellY(int bit) {
        return top + GRID_Y + (bit / 4) * (CELL + CELL_GAP);
    }

    public int tabX(int index) {
        return left + RIGHT_X + index * (TAB_W + 2);
    }

    public int tabY() {
        return top + TAB_Y;
    }

    // ---- Rendering ----

    //? if >=26.1 {
    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(graphics, mouseX, mouseY, partialTick);
        PrayerGui.blit(graphics, PrayerSprites.BOOK, left, top, WIDTH, HEIGHT);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        PrayerData data = drawPages(graphics, mouseX, mouseY);
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
        if (data != null) {
            drawTooltips(graphics, data, mouseX, mouseY);
        }
    }
    //?} elif >=1.21 {
    /*/^ Screen.render draws this first, so the book and its pages land over the menu blur and under the widgets. ^/
    @Override
    public void renderBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(graphics, mouseX, mouseY, partialTick);
        PrayerGui.blit(graphics, PrayerSprites.BOOK, left, top, WIDTH, HEIGHT);
        drawPages(graphics, mouseX, mouseY);
    }

    @Override
    public void render(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        PrayerData data = ClientPrayer.data(minecraft);
        if (data != null) {
            drawTooltips(graphics, data, mouseX, mouseY);
        }
    }
    *///?} else {
    /*@Override
    public void render(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        // Screen.render does not draw the background before 1.21.
        renderBackground(graphics);
        PrayerGui.blit(graphics, PrayerSprites.BOOK, left, top, WIDTH, HEIGHT);
        PrayerData data = drawPages(graphics, mouseX, mouseY);
        super.render(graphics, mouseX, mouseY, partialTick);
        if (data != null) {
            drawTooltips(graphics, data, mouseX, mouseY);
        }
    }
    *///?}

    /** Draws both pages' contents; returns the data drawn, or null outside a world. */
    private PrayerData drawPages(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        PrayerData data = ClientPrayer.data(minecraft);
        if (data != null) {
            text.update(data, minecraft.player == null ? 0.0 : PrayerBonus.value(minecraft.player));
            extractLeftPage(graphics, data, mouseX, mouseY);
            extractTabs(graphics, data);
            extractSummary(graphics, data);
        }
        return data;
    }

    /** The hovered cell's or XP bar's tooltip; drawn after the widgets because older versions draw it at once. */
    private void drawTooltips(GuiGraphicsExtractor graphics, PrayerData data, int mouseX, int mouseY) {
        int pageLeft = left + 14;
        int hovered = slotAt(mouseX, mouseY);
        int mask = data.presetMask(shownPreset < 0 ? data.selectedPreset() : shownPreset);
        if (hovered >= 0) {
            PrayerGui.tooltip(graphics, font, PrayerTooltips.slot(PrayerSlot.byBit(hovered), data.level(),
                    PrayerRules.has(mask, PrayerSlot.byBit(hovered)), text.bonus), mouseX, mouseY);
        } else if (mouseX >= pageLeft && mouseX < pageLeft + 122 && mouseY >= top + 36 && mouseY < top + 46) {
            PrayerGui.tooltip(graphics, font, xpTooltip(data), mouseX, mouseY);
        }
    }

    private void extractLeftPage(GuiGraphicsExtractor graphics, PrayerData data, int mouseX, int mouseY) {
        int pageLeft = left + 14;
        PrayerGui.text(graphics, font, title, left + 75 - font.width(title) / 2, top + 11, TEAL, false);
        PrayerGui.text(graphics, font, text.level, pageLeft, top + 26, INK, false);
        PrayerGui.text(graphics, font, text.points, left + 136 - font.width(text.points), top + 26,
                data.points() <= 0 ? 0xFFA02020 : TEAL, false);
        PrayerGui.blit(graphics, PrayerSprites.XP_BAR, pageLeft, top + 38, 122, 6);
        int fill = Math.round(120 * PrayerXp.progress(data.xp(), data.level()));
        if (fill > 0) {
            PrayerGui.blitRegion(graphics, PrayerSprites.XP_BAR_FILL, 0, 0, pageLeft + 1, top + 39, fill, 4, -1);
        }
        int mask = data.presetMask(shownPreset < 0 ? data.selectedPreset() : shownPreset);
        int hovered = slotAt(mouseX, mouseY);
        for (int bit = 0; bit < PrayerSlot.COUNT; bit++) {
            extractCell(graphics, data, PrayerSlot.byBit(bit), mask, bit == hovered);
        }
    }

    private static Component xpTooltip(PrayerData data) {
        if (data.level() >= PrayerRules.MAX_LEVEL) {
            return Component.translatable("gui.wildycraft.prayer.xp_max", Math.round(data.xp()));
        }
        int next = PrayerXp.xpForLevel(data.level() + 1);
        return Component.translatable("gui.wildycraft.prayer.xp", Math.round(data.xp()), next, Math.max(0, Math.round(next - data.xp())));
    }

    private void extractCell(GuiGraphicsExtractor graphics, PrayerData data, PrayerSlot slot, int mask, boolean hovered) {
        int x = cellX(slot.ordinal());
        int y = cellY(slot.ordinal());
        boolean locked = slot.tier(data.level()) < 0;
        boolean selected = PrayerRules.has(mask, slot);
        PrayerGui.blit(graphics, locked ? PrayerSprites.CELL_LOCKED : selected ? PrayerSprites.CELL_SELECTED
                : hovered ? PrayerSprites.CELL_HOVER : PrayerSprites.CELL, x, y, CELL, CELL);
        PrayerGui.blit(graphics, PrayerSprites.icon(slot, data.level()), x + 5, y + 5, 16, 16,
                locked ? LOCKED_TINT : -1);
        if (locked) {
            PrayerGui.blit(graphics, PrayerSprites.LOCK, x + CELL - 10, y + CELL - 10, 8, 8);
        }
    }

    private void extractTabs(GuiGraphicsExtractor graphics, PrayerData data) {
        for (int i = 0; i < PrayerData.PRESETS; i++) {
            boolean selected = i == data.selectedPreset();
            int x = tabX(i);
            int y = tabY() - (selected ? 2 : 0);
            PrayerGui.blit(graphics, selected ? PrayerSprites.TAB_SELECTED : PrayerSprites.TAB, x, y, TAB_W,
                    TAB_H + (selected ? 2 : 0));
            String label = TAB_LABELS[i];
            PrayerGui.text(graphics, font, label, x + (TAB_W - font.width(label)) / 2, y + 5,
                    selected ? 0xFFFDF3D7 : INK_SOFT, selected);
        }
    }

    private void extractSummary(GuiGraphicsExtractor graphics, PrayerData data) {
        int x = left + RIGHT_X;
        PrayerGui.text(graphics, font, summaryTitle, x, top + 54, TEAL, false);
        PrayerGui.text(graphics, font, text.status, x + PAGE_WIDTH - font.width(text.status), top + 54,
                data.active() ? TEAL : INK_SOFT, false);
        for (int i = 0; i < text.summary.size(); i++) {
            PrayerGui.text(graphics, font, text.summary.get(i), x + 4, top + 68 + i * 9, INK, false);
        }
        PrayerGui.text(graphics, font, text.drain, x, top + 130, INK_SOFT, false);
        PrayerGui.text(graphics, font, text.duration, x, top + 141, INK_SOFT, false);
    }

    /** Text that depends on synced data, rebuilt only when that data changes rather than every frame. */
    private static final class PageText {
        private final List<Component> summary = new ArrayList<>(SUMMARY_LINES);
        private long signature = Long.MIN_VALUE;
        private double bonus;
        private Component level = Component.empty();
        private Component points = Component.empty();
        private Component status = Component.empty();
        private Component drain = Component.empty();
        private Component duration = Component.empty();

        void update(PrayerData data, double prayerBonus) {
            int mask = PrayerRules.sanitizeMask(data.presetMask(data.selectedPreset()), data.level());
            double drainRate = PrayerRules.effectiveDrainPerMinute(mask, data.level(), prayerBonus);
            int seconds = PrayerRules.durationSeconds(data.points(), data.drainAccumulator(), drainRate);
            long sig = ((long) mask << 40) ^ ((long) data.level() << 32) ^ ((long) data.points() << 24)
                    ^ ((long) (seconds & 0xFFFF) << 4)
                    ^ (data.active() ? 1L : 0L);
            if (sig == signature && bonus == prayerBonus) {
                return;
            }
            signature = sig;
            bonus = prayerBonus;
            level = Component.translatable("gui.wildycraft.prayer.level", data.level());
            points = Component.translatable("gui.wildycraft.prayer.points_short", data.points(), data.level());
            status = Component.translatable(data.active() ? "gui.wildycraft.prayer.on" : "gui.wildycraft.prayer.off");
            drain = Component.translatable("gui.wildycraft.prayer.drain", PrayerTooltips.rate(drainRate));
            duration = Component.translatable("gui.wildycraft.prayer.duration", PrayerTooltips.duration(seconds));
            rebuildSummary(mask, data.level());
        }

        private void rebuildSummary(int mask, int prayerLevel) {
            summary.clear();
            int count = Integer.bitCount(mask);
            if (count == 0) {
                summary.add(Component.translatable("gui.wildycraft.prayer.empty"));
                return;
            }
            for (int bit = 0; bit < PrayerSlot.COUNT && summary.size() < SUMMARY_LINES; bit++) {
                if ((mask & (1 << bit)) != 0) {
                    summary.add(Component.literal("\u2022 ").append(PrayerTooltips.name(PrayerSlot.byBit(bit), prayerLevel)));
                }
            }
            if (count > SUMMARY_LINES) {
                summary.set(SUMMARY_LINES - 1, Component.translatable("gui.wildycraft.prayer.more", count - SUMMARY_LINES + 1));
            }
        }
    }
}
