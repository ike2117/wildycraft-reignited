package wildycraft.qa;

import java.util.Map;
import java.util.TreeMap;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforgespi.language.IModInfo;

/**
 * Test-only NeoForge mod that qa/packaged/probe.gradle installs next to the packaged Wildycraft release jar on a production
 * server. See {@link Probe}.
 */
@Mod("wildycraft_qa_probe")
public final class PackagedProbe {
    public PackagedProbe() {
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, PackagedProbe::onServerStarted);
    }

    private static void onServerStarted(ServerStartedEvent event) {
        Map<String, Probe.LoadedMod> mods = new TreeMap<>();
        for (IModInfo mod : ModList.get().getMods()) {
            mods.put(mod.getModId(), new Probe.LoadedMod(mod.getVersion().toString(), mod.getOwningFile().getFile().getFilePath()));
        }
        Probe.run((boolean) environment("production", "isProduction"), environment("dist", "getDist") == Dist.DEDICATED_SERVER, mods);
    }

    /** What FMLEnvironment says: a field up to 1.21.1 and a method later. */
    private static Object environment(String field, String method) {
        try {
            try {
                return FMLEnvironment.class.getMethod(method).invoke(null);
            } catch (NoSuchMethodException e) {
                return FMLEnvironment.class.getField(field).get(null);
            }
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("cannot tell the environment", e);
        }
    }
}
