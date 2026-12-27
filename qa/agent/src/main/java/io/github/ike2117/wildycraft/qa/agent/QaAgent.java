package io.github.ike2117.wildycraft.qa.agent;

import java.lang.instrument.ClassFileTransformer;
import java.lang.instrument.Instrumentation;
import java.security.ProtectionDomain;
import java.util.Map;
import java.util.Set;
import java.util.function.UnaryOperator;
import java.util.jar.JarFile;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Label;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

/**
 * Test-only Java agent for the Wildycraft gameplay harness. It is never part of a release jar or a normal launch: only
 * the QA launch specs written by {@code ./gradlew qaPrepare} add {@code -javaagent}, and even then it does nothing unless
 * {@code -Dwildycraft.qa.spec} names a run spec.
 *
 * <p>The agent appends the one-class bridge jar to the bootstrap class path, so every loader's game class loader can
 * see it. {@code Minecraft.tick()} calls {@code QaBridge.beforeTick(this)} first and {@code QaBridge.onTick(this)} before each
 * return, and {@code Minecraft.runTick(boolean)} calls {@code QaBridge.onFrame(this)} first.
 * A frame that the runtime does not want drawn ({@code QaBridge.skipFrame}) leaves out {@code Minecraft.renderFrame(boolean)}
 * or, before 26.1, the copy to the window in {@code RenderTarget.blitToScreen(int, int)}. The integrated server calls
 * {@code QaBridge.afterServerTick(this)} first in {@code MinecraftServer.waitUntilNextTick()}. In a dedicated server
 * ({@code -Dwildycraft.qa.side=server}) only {@code MinecraftServer.tickServer} is hooked, in the same way as the tick.
 * {@code -Dwildycraft.qa.timers=true} adds the {@link StageTimers} of the chunk generation benchmark.
 */
public final class QaAgent {
    static final String BRIDGE = "io/github/ike2117/wildycraft/qa/bootstrap/QaBridge";
    private static final String RENDER_TARGET = "com/mojang/blaze3d/pipeline/RenderTarget";
    /** Also the integrated server's: it waits for the next tick after each one, paused or not. */
    private static final String INTEGRATED = "net/minecraft/server/MinecraftServer";
    private static final boolean SERVER = "server".equals(System.getProperty("wildycraft.qa.side"));
    private static final String MINECRAFT = SERVER ? "net/minecraft/server/MinecraftServer" : "net/minecraft/client/Minecraft";
    private static final String TICK = SERVER ? "tickServer(Ljava/util/function/BooleanSupplier;)V" : "tick()V";

    private QaAgent() {
    }

    public static void premain(String args, Instrumentation inst) throws Exception {
        if (System.getProperty("wildycraft.qa.spec") == null) {
            return;
        }
        String bridge = System.getProperty("wildycraft.qa.bridge");
        if (bridge == null) {
            throw new IllegalStateException("wildycraft.qa.bridge is not set");
        }
        inst.appendToBootstrapClassLoaderSearch(new JarFile(bridge));
        inst.addTransformer(new TickHook(inst));
        if (Boolean.getBoolean("wildycraft.qa.timers")) {
            inst.addTransformer(new StageTimers(inst));
        }
        if (!SERVER) {
            // 26.1 has no such method, and copies the finished picture to the window in renderFrame.
            inst.addTransformer(new StartHook(inst, RENDER_TARGET, "blitToScreen(II)V", false, QaAgent::skippable));
            inst.addTransformer(new StartHook(inst, INTEGRATED, "waitUntilNextTick()V", true, QaAgent::serverTicked));
        }
    }

    /** Named game modules (ModLauncher) must read the bootstrap loader's unnamed module before their classes use the bridge. */
    static void readBridge(Instrumentation inst, Module module) throws ClassNotFoundException {
        if (module == null || !module.isNamed()) {
            return;
        }
        Module boot = Class.forName(BRIDGE.replace('/', '.'), false, null).getModule();
        if (!module.canRead(boot)) {
            inst.redefineModule(module, Set.of(boot), Map.of(), Map.of(), Set.of(), Map.of());
        }
    }

    /** An exception in a transformer would only leave the class as it is. */
    static byte[] fail(String name, Throwable cause) {
        System.err.println("[wildycraft-qa] FATAL: cannot hook " + name + ": " + cause);
        cause.printStackTrace();
        Runtime.getRuntime().halt(70);
        return null;
    }

    private static void callBridge(MethodVisitor mv, String method) {
        mv.visitVarInsn(Opcodes.ALOAD, 0);
        mv.visitMethodInsn(Opcodes.INVOKESTATIC, BRIDGE, method, "(Ljava/lang/Object;)V", false);
    }

    /** At the start of a method without a result: return if this frame is not drawn. */
    private static MethodVisitor skippable(MethodVisitor target) {
        return new MethodVisitor(Opcodes.ASM9, target) {
            @Override
            public void visitCode() {
                super.visitCode();
                Label draw = new Label();
                mv.visitFieldInsn(Opcodes.GETSTATIC, BRIDGE, "skipFrame", "Z");
                mv.visitJumpInsn(Opcodes.IFEQ, draw);
                mv.visitInsn(Opcodes.RETURN);
                mv.visitLabel(draw);
                mv.visitFrame(Opcodes.F_SAME, 0, null, 0, null);
                // Keeps this frame apart from one that the method itself may start with.
                mv.visitInsn(Opcodes.NOP);
            }
        };
    }

    private static MethodVisitor serverTicked(MethodVisitor target) {
        return new MethodVisitor(Opcodes.ASM9, target) {
            @Override
            public void visitCode() {
                super.visitCode();
                callBridge(mv, "afterServerTick");
            }
        };
    }

    /** Adds code to the start of one method of a class. */
    private static final class StartHook implements ClassFileTransformer {
        private final Instrumentation inst;
        private final String owner;
        private final String hooked;
        private final boolean required;
        private final UnaryOperator<MethodVisitor> code;

        StartHook(Instrumentation inst, String owner, String hooked, boolean required, UnaryOperator<MethodVisitor> code) {
            this.inst = inst;
            this.owner = owner;
            this.hooked = hooked;
            this.required = required;
            this.code = code;
        }

        @Override
        public byte[] transform(Module module, ClassLoader loader, String name, Class<?> redefined,
                                ProtectionDomain domain, byte[] bytes) {
            if (redefined != null || !owner.equals(name)) {
                return null;
            }
            try {
                readBridge(inst, module);
                ClassReader reader = new ClassReader(bytes);
                ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
                boolean[] patched = {false};
                reader.accept(new ClassVisitor(Opcodes.ASM9, writer) {
                    @Override
                    public MethodVisitor visitMethod(int access, String method, String desc, String signature,
                                                     String[] exceptions) {
                        MethodVisitor mv = super.visitMethod(access, method, desc, signature, exceptions);
                        if (!hooked.equals(method + desc)) {
                            return mv;
                        }
                        patched[0] = true;
                        return code.apply(mv);
                    }
                }, 0);
                if (required && !patched[0]) {
                    throw new IllegalStateException(hooked + " not found");
                }
                return writer.toByteArray();
            } catch (Throwable t) {
                return fail(owner, t);
            }
        }
    }

    private static final class TickHook implements ClassFileTransformer {
        private final Instrumentation inst;
        private volatile boolean done;

        TickHook(Instrumentation inst) {
            this.inst = inst;
        }

        @Override
        public byte[] transform(Module module, ClassLoader loader, String name, Class<?> redefined,
                                ProtectionDomain domain, byte[] bytes) {
            if (done || redefined != null || !MINECRAFT.equals(name)) {
                return null;
            }
            try {
                readBridge(inst, module);
                ClassReader reader = new ClassReader(bytes);
                ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
                boolean[] patched = {false, SERVER};
                reader.accept(new ClassVisitor(Opcodes.ASM9, writer) {
                    @Override
                    public MethodVisitor visitMethod(int access, String method, String desc, String signature,
                                                     String[] exceptions) {
                        MethodVisitor mv = super.visitMethod(access, method, desc, signature, exceptions);
                        if (TICK.equals(method + desc)) {
                            patched[0] = true;
                            // After each tick: game-state steps of the running test.
                            return new MethodVisitor(Opcodes.ASM9, mv) {
                                @Override
                                public void visitCode() {
                                    super.visitCode();
                                    if (!SERVER) {
                                        callBridge(mv, "beforeTick");
                                    }
                                }

                                @Override
                                public void visitInsn(int opcode) {
                                    if (opcode == Opcodes.RETURN) {
                                        callBridge(mv, "onTick");
                                    }
                                    super.visitInsn(opcode);
                                }
                            };
                        }
                        if (!SERVER && "runTick".equals(method) && "(Z)V".equals(desc)) {
                            patched[1] = true;
                            // Before each frame, after the previous one was rendered: screenshots.
                            return new MethodVisitor(Opcodes.ASM9, mv) {
                                @Override
                                public void visitCode() {
                                    super.visitCode();
                                    callBridge(mv, "onFrame");
                                }
                            };
                        }
                        return "renderFrame(Z)V".equals(method + desc) ? skippable(mv) : mv;
                    }
                }, 0);
                if (!patched[0] || !patched[1]) {
                    throw new IllegalStateException(TICK + " or runTick(Z)V not found");
                }
                done = true;
                return writer.toByteArray();
            } catch (Throwable t) {
                return fail(MINECRAFT, t);
            }
        }
    }
}
