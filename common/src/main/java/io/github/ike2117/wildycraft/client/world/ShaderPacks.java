package io.github.ike2117.wildycraft.client.world;

import io.github.ike2117.wildycraft.WildycraftMod;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;

/**
 * Whether a shader pack of Iris draws the world, or of Oculus, which has the same API. Neither has to be there, so this looks for
 * the API by its name and asks it through a method handle.
 */
public final class ShaderPacks {
    private static final String API = "net.irisshaders.iris.api.v0.IrisApi";
    /** The answer where there is no such mod. */
    private static final MethodHandle NEVER = MethodHandles.constant(boolean.class, false);
    /** The answer where there is one that cannot be asked, which is the safer one for what a pack might draw wrongly. */
    private static final MethodHandle PERHAPS = MethodHandles.constant(boolean.class, true);
    /** After the others, which it needs. */
    public static final ShaderPacks INSTANCE = new ShaderPacks();

    /** Takes nothing and returns a boolean. */
    private MethodHandle inUse = find();

    private ShaderPacks() {
    }

    private static MethodHandle find() {
        try {
            Class<?> api = Class.forName(API, true, ShaderPacks.class.getClassLoader());
            MethodHandles.Lookup lookup = MethodHandles.publicLookup();
            Object instance = lookup.findStatic(api, "getInstance", MethodType.methodType(api)).invoke();
            return lookup.findVirtual(api, "isShaderPackInUse", MethodType.methodType(boolean.class)).bindTo(instance);
        } catch (ClassNotFoundException absent) {
            WildycraftMod.LOGGER.debug("No Iris or Oculus, so no shader packs");
            return NEVER;
        } catch (Throwable broken) { // checkstyle:allow r5broadcatch: a method handle may throw anything, and the game goes on without it
            WildycraftMod.LOGGER.warn("Cannot ask Iris or Oculus for its shader pack, so one is taken to be in use", broken);
            return PERHAPS;
        }
    }

    public boolean areInUse() {
        try {
            return (boolean) inUse.invokeExact();
        } catch (Throwable broken) { // checkstyle:allow r5broadcatch: as above, and it is not asked again
            WildycraftMod.LOGGER.warn("Iris or Oculus does not say whether it uses a shader pack, so one is taken to be in use", broken);
            inUse = PERHAPS;
            return true;
        }
    }

    /** Whether there is a mod for shader packs that cannot be asked. Only after {@link #areInUse}, which may find that out. */
    public boolean isUnknown() {
        return inUse == PERHAPS;
    }
}
