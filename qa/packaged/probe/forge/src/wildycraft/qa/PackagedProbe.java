package wildycraft.qa;

import java.util.Map;
import java.util.TreeMap;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.forgespi.language.IModInfo;

/**
 * Test-only Forge mod that qa/packaged/probe.gradle installs next to the packaged Wildycraft release jar on a production
 * server. See {@link Probe}.
 */
@Mod("wildycraft_qa_probe")
public final class PackagedProbe {
    public PackagedProbe() {
        MinecraftForge.EVENT_BUS.addListener(EventPriority.LOWEST, PackagedProbe::onServerStarted);
    }

    private static void onServerStarted(ServerStartedEvent event) {
        Map<String, Probe.LoadedMod> mods = new TreeMap<>();
        for (IModInfo mod : ModList.get().getMods()) {
            mods.put(mod.getModId(), new Probe.LoadedMod(mod.getVersion().toString(), mod.getOwningFile().getFile().getFilePath()));
        }
        Probe.run(FMLEnvironment.production, FMLEnvironment.dist == Dist.DEDICATED_SERVER, mods);
    }
}
