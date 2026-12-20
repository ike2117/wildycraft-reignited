// Deliberately breaks every rule in ../checkstyle.xml. Never compiled: ./gradlew checkstyleRulesTest checks that
// each line marked "expect: <id>" is reported with that id, and that no other line is reported.
package fixtures;

import net.minecraft.client.Minecraft; // expect: r6clientimport
import java.lang.reflect.Field; // expect: r8reflection
import static net.minecraft.client.Minecraft.getInstance; // expect: r6clientimport
import com.mojang.blaze3d.vertex.PoseStack; // expect: r6clientimport
import java.lang.reflect.Method; // checkstyle:allow r8reflection: shows that an import can be excused

class Violations {
    private static int counter; // expect: r6static
    private static final java.util.Map<String, String> CACHE = new HashMap<>(); // expect: r6static
    private static final int LIMIT = 4;
    public int exposed; // expect: r6visibility
    public final int constant = 1;
    protected int inherited;
    @Shadow public float shadowed;
    private static final Object FQN = new java.util.HashMap<>(); // expect: r6static
    private static final Object SYNC = Collections.synchronizedList(new ArrayList<>()); // expect: r6static
    private static final Object COUNT = new AtomicInteger(); // expect: r6static
    private static final Object FAST = new Int2ObjectOpenHashMap<>(); // expect: r6static
    private static final Object GUAVA = Maps.newHashMap(); // expect: r6static
    static final int[] SHARED = {1}; // expect: r6static
    private static final Direction[] DIRECTIONS = Direction.values();
    private static final Object FIXED = List.copyOf(new ArrayList<>());
    private static final Object LATE;

    static {
        LATE = new HashMap<>(); // expect: r6static
    }

    interface Leaky {
        Object LIST = new ArrayList<>(); // expect: r6static
        Object NAME = "fine";
    }

    static class FixtureRenderState {
        public float wingFlap;
    }

    int recurse(int depth) {
        return recurse(depth - 1); // expect: r1recursion
    }

    int overload(int a) {
        return overload(a, LIMIT);
    }

    void nesting(boolean a) {
        if (a) {
            for (int i = 0; i < LIMIT; i++) {
                if (a) {
                    if (a) { // expect: r1nesting
                        counter++;
                    }
                }
            }
        } else if (a) {
            counter++;
        }
    }

    void callbacks(Executor server, List<String> list, boolean a) {
        server.execute(() -> this.callbacks(server, list, a));
        list.forEach(s -> callbacks(server, list, a)); // expect: r1recursion
        if (a) {
            for (String s : list) {
                Runnable task = () -> {
                    if (a) {
                        if (s != null) {
                            counter++;
                        }
                    }
                };
                Runnable anonymous = new Runnable() {
                    public void run() {
                        if (a) {
                            if (s != null) {
                                counter++;
                            }
                        }
                    }
                };
            }
        }
    }

    void clientNames() {
        net.minecraft.client.Minecraft.getInstance(); // expect: r6clientimport
    }

    void submit(List<String> list) {
        list.parallelStream(); // expect: r3hotpath
        Stream.of("a"); // expect: r3hotpath
        int[] scratch = {1}; // expect: r3hotpath
    }

    void baseTick() {
        Object leak = new Object(); // expect: r3hotpath
    }

    void customServerAiStep() {
        Object leak = new Object(); // expect: r3hotpath
    }

    void moreMisses(Field field, Optional<Exception> problem) {
        field.trySetAccessible(); // expect: r8access
        try {
            counter++;
        } catch (IllegalStateException e) { // expect: r5emptycatch
            ;
        }
        try {
            counter++;
        } catch (IllegalStateException e) { // expect: r5emptycatch
            {
            }
        }
        problem.ifPresent(Throwable::printStackTrace); // expect: r5stacktrace
        getLevel().getServer().getPlayerList(); // expect: r9chain
    }

    @org.spongepowered.asm.mixin.Overwrite // expect: r8overwrite
    void qualified() {
    }

    void loops(boolean a) {
        while (true) { // expect: r2loop
            break;
        }
        do { // expect: r2loop
            break;
        } while (true);
        for (;;) { // expect: r2loop
            break;
        }
        for (int i = 0; true; i++) { // expect: r2loop
            break;
        }
        int steps = 0;
        while (a && steps++ < LIMIT) {
            counter++;
        }
        do {
            counter++;
        } while (steps++ < LIMIT);
    }

    void tick() {
        Object pos = new Object(); // expect: r3hotpath
        Runnable r = () -> counter++; // expect: r3hotpath
        list.stream(); // expect: r3hotpath
        if (pos == null) {
            throw new IllegalStateException("allowed");
        }
    }

    void tooLong() { // expect: r4length
        counter = 0;
        counter = 1;
        counter = 2;
        counter = 3;
        counter = 4;
        counter = 5;
        counter = 6;
        counter = 7;
        counter = 8;
        counter = 9;
        counter = 10;
        counter = 11;
        counter = 12;
        counter = 13;
        counter = 14;
        counter = 15;
        counter = 16;
        counter = 17;
        counter = 18;
        counter = 19;
        counter = 20;
        counter = 21;
        counter = 22;
        counter = 23;
        counter = 24;
        counter = 25;
        counter = 26;
        counter = 27;
        counter = 28;
        counter = 29;
        counter = 30;
        counter = 31;
        counter = 32;
        counter = 33;
        counter = 34;
        counter = 35;
        counter = 36;
        counter = 37;
        counter = 38;
        counter = 39;
        counter = 40;
        counter = 41;
        counter = 42;
        counter = 43;
        counter = 44;
        counter = 45;
        counter = 46;
        counter = 47;
        counter = 48;
        counter = 49;
        counter = 50;
        counter = 51;
        counter = 52;
        counter = 53;
        counter = 54;
        counter = 55;
        counter = 56;
        counter = 57;
        counter = 58;
        counter = 59;
    }

    void errors(Field field) {
        try {
            field.setAccessible(true); // expect: r8access
        } catch (SecurityException e) { // expect: r5emptycatch
            // A comment is not handling.
        }
        try {
            counter++;
        } catch (Exception e) { // expect: r5broadcatch
            e.printStackTrace(); // expect: r5stacktrace
        }
    }

    @Overwrite // expect: r8overwrite
    void chains(Level level) {
        level.getServer().getLevel(null).getServer(); // expect: r9chain
        level.getServer().getLevel(null);
    }

    @SuppressWarnings("checkstyle:r2loop") // A justified exception.
    void suppressed() {
        while (true) {
            break;
        }
    }
}
