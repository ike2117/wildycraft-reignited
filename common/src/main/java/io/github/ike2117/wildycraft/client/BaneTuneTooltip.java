package io.github.ike2117.wildycraft.client;

import io.github.ike2117.wildycraft.block.EncounterData;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

public final class BaneTuneTooltip {
    public static Component line(ItemStack stack) {
        String id = EncounterData.getString(EncounterData.customData(stack), "BaneTune");
        return id.isEmpty() ? null : EncounterData.type(id)
                .map(type -> Component.literal("Tuned: ").append(type.getDescription())).orElse(null);
    }

    public static void append(ItemStack stack, List<Component> lines) {
        Component line = line(stack);
        if (line != null) lines.add(line);
    }
}
