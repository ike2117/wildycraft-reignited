package io.github.ike2117.wildycraft.forge;

import io.github.ike2117.wildycraft.WildycraftMod;
import net.minecraftforge.fml.common.Mod;

@Mod(WildycraftMod.MOD_ID)
public final class WildycraftForge {
    public WildycraftForge() {
        WildycraftMod.init();
    }
}
