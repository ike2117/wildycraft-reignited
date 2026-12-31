package wildycraft.qa;

import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Handle;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.InvokeDynamicInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * Whether every method and field that the release jar uses exists on this server under that name. Minecraft's members
 * have other names in production on 1.20.1, and code that was not renamed only fails when it runs. Client code is left
 * out, as a dedicated server lacks the classes it uses, and so is code for optional mods that are not installed.
 */
final class LinkChecks {
    private static final String OWN = "io/github/ike2117/wildycraft/";
    private static final int MAX_REPORTED = 20;

    /** Members of a class and everything above it, as name and descriptor. Fields have no parentheses in theirs. */
    private final Map<String, Set<String>> members = new HashMap<>();
    private final Set<String> missing = new TreeSet<>();
    private int references;

    private LinkChecks() {
    }

    static void run(Checks checks, ReleaseJar jar) throws Exception {
        List<String> classes = jar.names().stream().filter(name -> name.startsWith(OWN) && name.endsWith(".class")).toList();
        List<String> shared = classes.stream().filter(name -> !name.contains("/client/"))
                .filter(name -> optionalMod(name) == null || Probe.list("requiredMods").contains(optionalMod(name))).toList();
        LinkChecks links = new LinkChecks();
        for (String name : shared) {
            links.scan(jar.node(name));
        }
        checks.check("every Minecraft, loader and mod member used exists here", links.references > 1000 && links.missing.isEmpty(),
                links.references + " references in " + shared.size() + " classes, " + (classes.size() - shared.size())
                        + " client classes and classes for optional mods left out, missing " + links.missing.size() + ": "
                        + links.missing.stream().limit(MAX_REPORTED).toList());
    }

    /** The optional mod whose classes this one uses, or null if it uses none, as most in the compat packages do. */
    private static String optionalMod(String name) {
        if (!name.contains("/compat/")) {
            return null;
        }
        if (name.contains("Jade")) {
            return "jade";
        }
        if (name.contains("EveryCompat")) {
            return "everycomp";
        }
        return name.contains("/compat/WaystonesHook") ? "waystones" : null;
    }

    private void scan(ClassNode node) throws IOException {
        for (MethodNode method : node.methods) {
            for (AbstractInsnNode insn : method.instructions) {
                if (insn instanceof MethodInsnNode call) {
                    reference(node, call.owner, call.name + call.desc);
                } else if (insn instanceof FieldInsnNode field) {
                    reference(node, field.owner, field.name + " " + field.desc);
                } else if (insn instanceof InvokeDynamicInsnNode dynamic) {
                    for (Object argument : dynamic.bsmArgs) {
                        if (argument instanceof Handle handle) {
                            String separator = handle.getDesc().startsWith("(") ? "" : " ";
                            reference(node, handle.getOwner(), handle.getName() + separator + handle.getDesc());
                        }
                    }
                }
            }
        }
    }

    private void reference(ClassNode from, String owner, String member) throws IOException {
        // Mixin classes cannot be loaded; what they shadow is checked when they are applied. The JDK is not renamed.
        if (owner.startsWith("[") || owner.startsWith("java/") || owner.startsWith(OWN) && owner.contains("/mixin/")
                || owner.contains("/client/") && owner.startsWith(OWN)) {
            return;
        }
        references++;
        if (!membersOf(owner).contains(member)) {
            missing.add(owner + "." + member + " in " + from.name.substring(from.name.lastIndexOf('/') + 1));
        }
    }

    private Set<String> membersOf(String owner) throws IOException {
        Set<String> known = members.get(owner);
        if (known == null) {
            known = new HashSet<>();
            members.put(owner, known);
            Class<?> type;
            try {
                type = Class.forName(owner.replace('/', '.'), false, LinkChecks.class.getClassLoader());
            } catch (ClassNotFoundException | LinkageError | RuntimeException e) {
                missing.add(owner + " cannot be loaded: " + e); // Forge throws a RuntimeException for client classes.
                return known;
            }
            collect(type, known);
        }
        return known;
    }

    private static void collect(Class<?> owner, Set<String> into) throws IOException {
        Set<Class<?>> seen = new HashSet<>();
        Deque<Class<?>> pending = new ArrayDeque<>(List.of(owner));
        while (!pending.isEmpty()) {
            Class<?> type = pending.pop();
            if (!seen.add(type)) {
                continue;
            }
            declared(type, type == owner, into);
            if (type.getSuperclass() != null) {
                pending.push(type.getSuperclass());
            } else if (type.isInterface()) {
                pending.push(Object.class);
            }
            pending.addAll(List.of(type.getInterfaces()));
        }
    }

    private static void declared(Class<?> type, boolean constructors, Set<String> into) throws IOException {
        try {
            for (Method method : type.getDeclaredMethods()) {
                into.add(method.getName() + Type.getMethodDescriptor(method));
            }
            for (Field field : type.getDeclaredFields()) {
                into.add(field.getName() + " " + Type.getDescriptor(field.getType()));
            }
            for (Constructor<?> constructor : constructors ? type.getDeclaredConstructors() : new Constructor<?>[0]) {
                into.add("<init>" + Type.getConstructorDescriptor(constructor));
            }
        } catch (LinkageError | RuntimeException e) {
            // A class for both sides can have client classes in its signatures, which reflection cannot look at here.
            System.out.println("QA reading the members of " + type.getName() + " from its file: " + e);
            readDeclared(type, constructors, into);
        }
    }

    private static void readDeclared(Class<?> type, boolean constructors, Set<String> into) throws IOException {
        ClassNode node = new ClassNode();
        try (InputStream in = type.getResourceAsStream("/" + type.getName().replace('.', '/') + ".class")) {
            if (in == null) {
                throw new IOException("no class file of " + type);
            }
            new ClassReader(in).accept(node, ClassReader.SKIP_CODE);
        }
        for (MethodNode method : node.methods) {
            if (constructors || !method.name.equals("<init>")) {
                into.add(method.name + method.desc);
            }
        }
        for (FieldNode field : node.fields) {
            into.add(field.name + " " + field.desc);
        }
    }
}
