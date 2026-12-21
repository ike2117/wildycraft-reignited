package io.github.ike2117.wildycraft.client.prayer;

import dev.architectury.event.events.client.ClientTooltipEvent;
import io.github.ike2117.wildycraft.prayer.PrayerBonus;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ItemStack;
//? if >=1.21 {
import io.github.ike2117.wildycraft.WildycraftMod;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.enchantment.Enchantment;
//?} else {
/*import dev.architectury.platform.Platform;
import io.github.ike2117.wildycraft.prayer.PrayerCombat;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
*///?}
//? if >=26.1 {
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.equipment.Equippable;
//?} elif >=1.21 {
/*import net.minecraft.world.item.Equipable;
*///?}
import org.jetbrains.annotations.Nullable;

/**
 * Shows Devotion as part of an item's own Prayer Bonus: each attribute section of the tooltip lists one net Prayer
 * Bonus line (a -2 helmet with Devotion III shows "When on Head: +1 Prayer Bonus"). Display only; the modifiers that
 * equipping applies are unchanged.
 *
 * <p>The lines are rebuilt after the vanilla tooltip, in Architectury's item tooltip event (Fabric API's
 * ItemTooltipCallback, Forge's and NeoForge's ItemTooltipEvent), from the item's modifiers rather than the text, so the
 * vanilla and NeoForge line formats are both handled. On 1.20.1 the loaders add Devotion to the modifiers of the slots
 * where it applies, so each section already holds it and only its lines are merged. From 1.21 Devotion is a
 * data-driven enchantment in the "any" slot group, which vanilla lists under its own "When equipped:" section; its
 * amount moves to the section of the item's own slot (the main hand for gear without one). Nothing changes when the
 * attribute lines are hidden or use a format this does not recognise, or on 1.20.1 with Apothic Attributes, which
 * merges them itself.
 */
public final class DevotionTooltip {
    private static final String HEADING = "item.modifiers.";
    private static final String[] MODIFIER_KEYS = {"attribute.modifier.", "neoforge.modifier."};
    /** Item tooltips are short; a longer list is left alone, which bounds every scan below. */
    private static final int MAX_LINES = 256;

    private DevotionTooltip() {
    }

    /**
     * Client only. On 1.20.1 not registered with Apothic Attributes (Forge's Attributes Lib), whose tooltip already
     * merges an attribute's lines per slot. From 1.21 Apothic keeps NeoForge's tooltip, which lists Devotion under
     * "When equipped:" like vanilla, so the merge still applies.
     */
    public static void register() {
        //? if >=1.21 {
        ClientTooltipEvent.ITEM.register((stack, lines, context, flag) -> merge(stack, lines));
        //?} else {
        /*if (!Platform.isModLoaded(PrayerCombat.APOTHIC_ID)) {
            ClientTooltipEvent.ITEM.register((stack, lines, flag) -> merge(stack, lines));
        }
        *///?}
    }

    /**
     * Rewrites the Prayer Bonus lines of a Devotion item's tooltip in place. Built on hover like the rest of the
     * tooltip; items without Devotion return before any allocation.
     */
    static void merge(ItemStack stack, List<Component> lines) {
        Objects.requireNonNull(stack, "stack");
        Objects.requireNonNull(lines, "lines");
        if (stack.isEmpty() || lines.isEmpty() || lines.size() > MAX_LINES || !hasDevotion(stack)) {
            return;
        }
        Totals totals = Totals.of(stack);
        if (totals == null) {
            return;
        }
        List<Component> merged = rewrite(lines, totals);
        if (merged != null) {
            lines.clear();
            lines.addAll(merged);
        }
    }

    /** The tooltip with one net Prayer Bonus line per section, or null to leave it as it is. */
    @Nullable
    private static List<Component> rewrite(List<Component> lines, Totals totals) {
        List<Component> out = new ArrayList<>(lines.size() + 3);
        Section section = new Section();
        for (Component line : lines) {
            int group = headingGroup(line, totals);
            if (group >= 0) {
                section.close(out, totals);
                section.open(group, out.size());
                out.add(line);
            } else if (section.isOpen() && isModifierLine(line)) {
                section.add(out, line);
            } else {
                section.close(out, totals);
                out.add(line);
            }
        }
        section.close(out, totals);
        if (!section.sawPrayer) {
            return null;
        }
        return placeMovedDevotion(out, totals, section) ? out : null;
    }

    /** Adds the item's slot section for Devotion moved out of "When equipped:" when the item had no such section. */
    private static boolean placeMovedDevotion(List<Component> out, Totals totals, Section section) {
        if (totals.natural < 0 || section.naturalShown || totals.amounts[totals.natural] == 0.0) {
            return true;
        }
        if (section.anyEnd < 0) {
            return false;
        }
        out.add(section.anyEnd, Component.empty());
        out.add(section.anyEnd + 1, Component.translatable(totals.headings[totals.natural]).withStyle(ChatFormatting.GRAY));
        out.add(section.anyEnd + 2, line(totals.amounts[totals.natural]));
        return true;
    }

    /** The index of the slot section a heading line opens, or -1 if the line is not a section heading. */
    private static int headingGroup(Component line, Totals totals) {
        String key = key(line);
        if (key == null || !key.startsWith(HEADING)) {
            return -1;
        }
        for (int i = 0; i < totals.headings.length; i++) {
            if (key.equals(totals.headings[i])) {
                return i;
            }
        }
        return -1;
    }

    /** An attribute modifier line in vanilla's or NeoForge's format, possibly behind a literal indent. */
    private static boolean isModifierLine(Component line) {
        if (isModifierKey(key(line))) {
            return true;
        }
        List<Component> siblings = line.getSiblings();
        return !siblings.isEmpty() && isModifierKey(key(siblings.get(0)));
    }

    private static boolean isModifierKey(@Nullable String key) {
        if (key == null) {
            return false;
        }
        for (String prefix : MODIFIER_KEYS) {
            if (key.startsWith(prefix)) {
                return true;
            }
        }
        return false;
    }

    /** A modifier line naming the Prayer Bonus attribute. */
    private static boolean isPrayerLine(Component line) {
        if (!(line.getContents() instanceof TranslatableContents contents)) {
            return false;
        }
        for (Object arg : contents.getArgs()) {
            if (arg instanceof Component component && PrayerBonus.ATTRIBUTE_KEY.equals(key(component))) {
                return true;
            }
        }
        return false;
    }

    @Nullable
    private static String key(Component component) {
        return component.getContents() instanceof TranslatableContents contents ? contents.getKey() : null;
    }

    /** A vanilla-style additive Prayer Bonus line: "+1 Prayer Bonus" in blue, "-2 Prayer Bonus" in red. */
    private static Component line(double amount) {
        boolean positive = amount > 0.0;
        //? if >=1.21 {
        String value = ItemAttributeModifiers.ATTRIBUTE_MODIFIER_FORMAT.format(Math.abs(amount));
        //?} else {
        /*String value = ItemStack.ATTRIBUTE_MODIFIER_FORMAT.format(Math.abs(amount));
        *///?}
        return Component.translatable(positive ? "attribute.modifier.plus.0" : "attribute.modifier.take.0", value,
                Component.translatable(PrayerBonus.ATTRIBUTE_KEY)).withStyle(positive ? ChatFormatting.BLUE : ChatFormatting.RED);
    }

    //? if >=1.21 {
    private static boolean hasDevotion(ItemStack stack) {
        if (!stack.isEnchanted()) {
            return false;
        }
        for (Holder<Enchantment> enchantment : stack.getEnchantments().keySet()) {
            if (enchantment.is(PrayerBonus.DEVOTION)) {
                return true;
            }
        }
        return false;
    }

    /** The slot the item is worn in, or the main hand; Devotion's amount is listed under this slot's section. */
    private static EquipmentSlot naturalSlot(ItemStack stack) {
        //? if >=26.1 {
        Equippable equippable = stack.get(DataComponents.EQUIPPABLE);
        return equippable == null ? EquipmentSlot.MAINHAND : equippable.slot();
        //?} else {
        /*Equipable equipable = Equipable.get(stack);
        return equipable == null ? EquipmentSlot.MAINHAND : equipable.getEquipmentSlot();
        *///?}
    }

    /** Devotion's modifier ids are {@code wildycraft:enchantment.devotion/<slot group>} (devotion.json). */
    private static boolean isDevotion(AttributeModifier modifier) {
        var id = modifier.id();
        return WildycraftMod.MOD_ID.equals(id.getNamespace()) && id.getPath().startsWith("enchantment.devotion");
    }
    //?} else {
    /*private static boolean hasDevotion(ItemStack stack) {
        return stack.isEnchanted() && EnchantmentHelper.getItemEnchantmentLevel(PrayerBonus.DEVOTION.get(), stack) > 0;
    }
    *///?}

    /** The net Prayer Bonus each slot section should show, from the item's modifiers. */
    private static final class Totals {
        private final String[] headings;
        private final double[] amounts;
        private final boolean[] shown;
        /** 1.21+: the "any" section Devotion is listed under and the item's own slot section it moves to. */
        private int any = -1;
        private int natural = -1;
        private int current;
        private double devotion;
        private boolean unsupported;

        private Totals(int sections) {
            headings = new String[sections];
            amounts = new double[sections];
            shown = new boolean[sections];
        }

        //? if >=1.21 {
        @Nullable
        static Totals of(ItemStack stack) {
            EquipmentSlotGroup[] groups = EquipmentSlotGroup.values();
            Totals totals = new Totals(groups.length);
            for (EquipmentSlotGroup group : groups) {
                totals.current = group.ordinal();
                totals.headings[totals.current] = HEADING + group.getSerializedName();
                stack.forEachModifier(group, totals::accept);
            }
            if (totals.unsupported || totals.devotion == 0.0) {
                return null;
            }
            totals.any = EquipmentSlotGroup.ANY.ordinal();
            totals.natural = EquipmentSlotGroup.bySlot(naturalSlot(stack)).ordinal();
            totals.amounts[totals.natural] += totals.devotion;
            totals.shown[totals.natural] = true;
            return totals;
        }

        //? if >=26.1 {
        private void accept(Holder<Attribute> attribute, AttributeModifier modifier, ItemAttributeModifiers.Display display) {
            if (attribute.value() == PrayerBonus.PRAYER_BONUS.get() && !(display instanceof ItemAttributeModifiers.Display.Default)) {
                unsupported = true;
                return;
            }
            accept(attribute, modifier);
        }
        //?}

        /** Devotion is counted once, from the "any" group it is declared for; other modifiers by their section. */
        private void accept(Holder<Attribute> attribute, AttributeModifier modifier) {
            if (attribute.value() != PrayerBonus.PRAYER_BONUS.get()) {
                return;
            }
            if (modifier.operation() != AttributeModifier.Operation.ADD_VALUE) {
                unsupported = true;
            } else if (isDevotion(modifier)) {
                devotion += current == EquipmentSlotGroup.ANY.ordinal() ? modifier.amount() : 0.0;
            } else {
                amounts[current] += modifier.amount();
                shown[current] = true;
            }
        }
        //?} else {
        /*/^* 1.20.1: the slot's modifiers already include Devotion (Forge's event, the Fabric ItemStack mixin). ^/
        @Nullable
        static Totals of(ItemStack stack) {
            EquipmentSlot[] slots = EquipmentSlot.values();
            Totals totals = new Totals(slots.length);
            for (EquipmentSlot slot : slots) {
                int i = slot.ordinal();
                totals.headings[i] = HEADING + slot.getName();
                for (AttributeModifier modifier : stack.getAttributeModifiers(slot).get(PrayerBonus.attribute())) {
                    if (modifier.getOperation() != AttributeModifier.Operation.ADDITION) {
                        return null;
                    }
                    totals.amounts[i] += modifier.getAmount();
                    totals.shown[i] = true;
                }
            }
            return totals;
        }
        *///?}
    }

    /** The slot section being copied: its Prayer Bonus lines are dropped and one net line is added when it closes. */
    private static final class Section {
        private int group = -1;
        private int headingIndex;
        private boolean sawPrayer;
        private boolean naturalShown;
        /** Where the "any" section ended in the output, for a moved Devotion line; -1 if there was none. */
        private int anyEnd = -1;

        boolean isOpen() {
            return group >= 0;
        }

        void open(int section, int index) {
            group = section;
            headingIndex = index;
        }

        void add(List<Component> out, Component line) {
            if (isPrayerLine(line)) {
                sawPrayer = true;
            } else {
                out.add(line);
            }
        }

        /** Adds the net line, or drops the heading (and the blank line before it) of a section left empty. */
        void close(List<Component> out, Totals totals) {
            if (group < 0) {
                return;
            }
            double amount = totals.amounts[group];
            if (totals.shown[group] && amount != 0.0) {
                out.add(line(amount));
                naturalShown |= group == totals.natural;
            } else if (out.size() == headingIndex + 1) {
                out.remove(headingIndex);
                int blank = headingIndex - 1;
                if (blank >= 0 && out.get(blank).getString().isEmpty()) {
                    out.remove(blank);
                }
            }
            if (group == totals.any) {
                anyEnd = out.size();
            }
            group = -1;
        }
    }
}
