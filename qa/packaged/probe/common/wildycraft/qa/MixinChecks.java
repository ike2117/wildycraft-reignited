package wildycraft.qa;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.transformer.meta.MixinMerged;

/**
 * Whether every mixin that a dedicated server uses is really in its target class. Loading the target applies the mixin,
 * and as each config is required with one match per injector, a wrong name in the release jar makes that fail.
 */
final class MixinChecks {
    private static final String MIXIN = "Lorg/spongepowered/asm/mixin/Mixin;";
    /** Mixins whose code is only for older versions, so they are empty from 26.1 on. */
    private static final Set<String> EMPTY_FROM_26 = Set.of("ArmorStandMixin");

    private MixinChecks() {
    }

    static void run(Checks checks, ReleaseJar jar, String minecraft) throws Exception {
        List<String> configs = jar.names().stream().filter(name -> name.endsWith(".mixins.json") && !name.contains("/")).toList();
        checks.check("release jar holds the common and the loader's mixin config", configs.size() == 2, configs);
        for (String config : configs) {
            JsonObject json = JsonParser.parseString(new String(jar.read(config), StandardCharsets.UTF_8)).getAsJsonObject();
            JsonObject injectors = json.getAsJsonObject("injectors");
            checks.check(config + " does not tolerate a missing target", json.get("required").getAsBoolean()
                    && injectors != null && injectors.get("defaultRequire").getAsInt() >= 1, "injectors=" + injectors);
            String prefix = json.get("package").getAsString() + ".";
            List<String> both = names(json, "mixins");
            both.addAll(names(json, "server"));
            checks.check(config + " lists mixins for the server", !both.isEmpty(), both.size() + " mixins");
            if (!minecraft.startsWith("1.")) {
                both.removeAll(EMPTY_FROM_26);
            }
            for (String name : both) {
                checks.section("mixin " + prefix + name, () -> applied(checks, jar, prefix + name));
            }
            // A dedicated server has no client classes to apply these to.
            List<String> absent = names(json, "client").stream().filter(name -> !jar.has(classFile(prefix + name))).toList();
            checks.check(config + " has the class of every client mixin", absent.isEmpty(), "absent=" + absent);
        }
    }

    private static List<String> names(JsonObject config, String key) {
        List<String> names = new ArrayList<>();
        JsonArray array = config.has(key) ? config.getAsJsonArray(key) : new JsonArray();
        for (JsonElement element : array) {
            names.add(element.getAsString());
        }
        return names;
    }

    private static String classFile(String name) {
        return name.replace('.', '/') + ".class";
    }

    private static void applied(Checks checks, ReleaseJar jar, String mixin) throws Exception {
        List<String> targets = targets(jar.node(classFile(mixin)));
        checks.check("mixin " + simple(mixin) + " names a target", !targets.isEmpty(), targets);
        for (String target : targets) {
            Class<?> type = Class.forName(target, false, MixinChecks.class.getClassLoader());
            long merged = Stream.of(type.getDeclaredMethods()).filter(method -> isFrom(method, mixin)).count();
            boolean accessor = Stream.of(type.getInterfaces()).anyMatch(face -> face.getName().equals(mixin));
            checks.check("mixin " + mixin.substring(mixin.indexOf("wildycraft.") + 11) + " is applied to " + simple(target),
                    merged > 0 || accessor, merged + " merged methods, interface=" + accessor);
        }
    }

    private static boolean isFrom(Method method, String mixin) {
        MixinMerged origin = method.getAnnotation(MixinMerged.class);
        return origin != null && origin.mixin().equals(mixin);
    }

    private static List<String> targets(ClassNode mixin) {
        List<AnnotationNode> annotations = new ArrayList<>();
        annotations.addAll(mixin.visibleAnnotations == null ? List.of() : mixin.visibleAnnotations);
        annotations.addAll(mixin.invisibleAnnotations == null ? List.of() : mixin.invisibleAnnotations);
        List<String> targets = new ArrayList<>();
        for (AnnotationNode annotation : annotations) {
            if (!annotation.desc.equals(MIXIN) || annotation.values == null) {
                continue;
            }
            for (int i = 0; i + 1 < annotation.values.size(); i += 2) {
                Object key = annotation.values.get(i);
                if (key.equals("value") || key.equals("targets")) {
                    for (Object target : (List<?>) annotation.values.get(i + 1)) {
                        targets.add(target instanceof Type type ? type.getClassName() : target.toString().replace('/', '.'));
                    }
                }
            }
        }
        return targets;
    }

    private static String simple(String name) {
        return name.substring(name.lastIndexOf('.') + 1);
    }
}
