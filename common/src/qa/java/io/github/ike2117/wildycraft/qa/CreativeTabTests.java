package io.github.ike2117.wildycraft.qa;

import io.github.ike2117.wildycraft.WildycraftMod;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.CreativeModeTab;

/** The mod's own creative tab and vanilla's. What should be in them comes from the registry, so that no new item is forgotten. */
final class CreativeTabTests {
    private static final String TAB = WildycraftMod.MOD_ID + ":wildycraft";
    /** Items that are left out on purpose, of which there are none. Say why next to a new one. */
    private static final Set<String> HIDDEN = Set.of();
    private static final int PICTURES = 6;

    private CreativeTabTests() {
    }

    private static List<String> items() {
        return BuiltInRegistries.ITEM.keySet().stream().filter(id -> id.getNamespace().equals(WildycraftMod.MOD_ID)).map(Object::toString)
                .filter(id -> !HIDDEN.contains(id)).sorted().toList();
    }

    private static List<String> without(List<String> all, Set<String> found) {
        return all.stream().filter(item -> !found.contains(item)).toList();
    }

    /** Our tab has all of the mod's items, each once and nothing else, a name, and an icon. */
    static void ownTab(QaContext q) {
        List<String> all = items();
        q.input.openInventory();
        List<String> shown = q.input.creativeTabItems(TAB);
        QaContext.equal(without(all, new HashSet<>(shown)), List.of(), "items that are missing in the Wildycraft tab, see WildycraftTab");
        QaContext.equal(without(shown, new HashSet<>(all)), List.of(), "items in the Wildycraft tab that are not the mod's");
        QaContext.equal(shown.stream().filter(item -> Collections.frequency(shown, item) > 1).distinct().toList(), List.of(), "twice in the tab");
        q.client(() -> {
            CreativeModeTab tab = BuiltInRegistries.CREATIVE_MODE_TAB.stream()
                    .filter(each -> TAB.equals(String.valueOf(BuiltInRegistries.CREATIVE_MODE_TAB.getKey(each)))).findFirst().orElseThrow();
            QaContext.equal(tab.getDisplayName().getString(), "Wildycraft", "the tab's name");
            QaContext.equal(QaContext.id(tab.getIconItem()), "wildycraft:dragon_scimitar", "the tab's icon");
            return null;
        });
        q.note(shown.size() + " items");
        // Opened anew, the screen shows the page that the tab is on.
        q.input.closeScreen();
        q.input.openInventory();
        for (int i = 0; i < PICTURES; i++) {
            float scroll = (float) i / (PICTURES - 1);
            q.client(() -> {
                CreativeModeInventoryScreen screen = (CreativeModeInventoryScreen) q.mc.screen;
                QaReflect.set(screen, "scrollOffs", scroll);
                QaReflect.set(q.mc.mouseHandler, "xpos", 0.0); // Away from the items, or a tooltip covers them.
                screen.getMenu().scrollTo(scroll);
                return null;
            });
            q.ticks(2);
            q.screenshot("creative-tab_" + (i + 1) + ".png");
        }
        q.input.closeScreen();
    }

    /** Every item is still in one of vanilla's tabs as well. */
    static void vanillaTabs(QaContext q) {
        List<String> tabs = List.of("building_blocks", "natural_blocks", "functional_blocks", "tools_and_utilities", "combat",
                "food_and_drinks", "ingredients");
        Set<String> found = new HashSet<>();
        q.input.openInventory();
        tabs.forEach(tab -> found.addAll(q.input.creativeTabItems(tab)));
        q.input.closeScreen();
        // Every Compat has a setting for where its items go, and may only put them into a tab of its own.
        List<String> ours = items().stream().filter(item -> !item.startsWith("wildycraft:ec/")).toList();
        QaContext.equal(without(ours, found), List.of(), "items that are in no tab of vanilla's");
    }
}
