package io.github.ike2117.wildycraft.neoforge.compat;

import io.github.ike2117.wildycraft.WildycraftMod;
import net.mehvahdjukaar.every_compat.api.ECPlugin;
import net.mehvahdjukaar.every_compat.api.EveryCompatPlugin;
import net.mehvahdjukaar.every_compat.api.PluginEvent;

/** Every Compat finds this class by its annotation. Without that mod, nothing loads it. */
@ECPlugin
public final class EveryCompatAltarsPlugin implements EveryCompatPlugin {
    @Override
    public void register(PluginEvent event) {
        event.addModule(WildycraftMod.MOD_ID, () -> EveryCompatAltars.class);
    }
}
