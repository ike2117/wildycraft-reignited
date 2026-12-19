package wildycraft.qa;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;

/**
 * Every outcome of BirdsNestItem.rollReward, exhaustively: each roll of 100 and each amount draw, 260 cases. A scripted
 * RandomSource feeds the draws and records the bounds asked for, so the draw sequence is checked as well as the stack.
 * The table is transcribed from upstream/src/main/java/wildycraft/item/BirdsNest.java.
 */
final class NestChecks {
    /** One reward band: rolls [from, to), and the amount bound (0: a fixed count of 1 with no amount draw). */
    private record Band(int from, int to, String item, int amounts) {
        int cases() {
            return (to - from) * Math.max(amounts, 1);
        }
    }

    private static final List<Band> TABLE = List.of(
            new Band(0, 15, "minecraft:egg", 4),
            new Band(15, 30, "minecraft:wheat_seeds", 2),
            new Band(30, 50, "minecraft:pumpkin_seeds", 2),
            new Band(50, 70, "minecraft:melon_seeds", 2),
            new Band(70, 82, "minecraft:gold_nugget", 6),
            new Band(82, 89, "wildycraft:sapphire_ring", 0),
            new Band(89, 97, "minecraft:golden_apple", 0),
            new Band(97, 100, "wildycraft:diamond_ring", 0));
    private static final int CASES = 260;

    private NestChecks() {
    }

    static void run(Checks checks) throws Exception {
        Method roll = Class.forName("io.github.ike2117.wildycraft.item.BirdsNestItem").getDeclaredMethod("rollReward", RandomSource.class);
        roll.setAccessible(true);
        int total = 0;
        for (Band band : TABLE) {
            if (band.item().endsWith("_ring")) {
                int size = Reloaded.stack(band.item()).getMaxStackSize();
                checks.check(band.item() + " does not stack", size == 1, "max stack size=" + size);
            }
            List<String> failures = new ArrayList<>();
            for (int r = band.from(); r < band.to(); r++) {
                for (int a = 0; a < Math.max(band.amounts(), 1); a++) {
                    total++;
                    Script script = band.amounts() == 0 ? new Script(r) : new Script(r, a);
                    ItemStack out = (ItemStack) roll.invoke(null, script.random());
                    List<Integer> bounds = band.amounts() == 0 ? List.of(100) : List.of(100, band.amounts());
                    String want = (a + 1) + "x" + band.item();
                    String got = out.isEmpty() ? "EMPTY" : out.getCount() + "x" + BuiltInRegistries.ITEM.getKey(out.getItem());
                    if (!got.equals(want) || !script.bounds.equals(bounds) || script.used != script.values.length || script.problem != null) {
                        failures.add("roll=" + r + " amount=" + a + " got=" + got + " want=" + want + " draws=" + script.bounds
                                + " want=" + bounds + (script.problem == null ? "" : " problem=" + script.problem));
                    }
                }
            }
            String amounts = band.amounts() == 0 ? "1" : "1-" + band.amounts();
            checks.check("birds nest rolls " + band.from() + "-" + (band.to() - 1) + " -> " + amounts + " " + band.item(), failures.isEmpty(),
                    band.cases() + " cases" + (failures.isEmpty() ? "" : ", " + failures.size() + " failed, first: " + failures.get(0)));
        }
        checks.check("birds nest outcome cases", total == CASES, total + " (expected " + CASES + ")");
    }

    /** RandomSource whose nextInt(bound) returns queued values; anything else is reported as a problem. */
    private static final class Script implements InvocationHandler {
        final int[] values;
        final List<Integer> bounds = new ArrayList<>();
        int used;
        String problem;

        Script(int... values) {
            this.values = values;
        }

        RandomSource random() {
            return (RandomSource) Proxy.newProxyInstance(RandomSource.class.getClassLoader(), new Class<?>[] {RandomSource.class}, this);
        }

        @Override
        public Object invoke(Object proxy, Method method, Object[] args) {
            switch (method.getName()) {
                case "hashCode":
                    return System.identityHashCode(proxy);
                case "equals":
                    return proxy == args[0];
                case "toString":
                    return "ScriptedRandom";
                case "nextInt":
                    if (args != null && args.length == 1) {
                        int bound = (Integer) args[0];
                        bounds.add(bound);
                        if (used >= values.length) {
                            problem = "extra draw with bound " + bound;
                            return 0;
                        }
                        int value = values[used++];
                        if (value >= bound) {
                            problem = "scripted " + value + " outside bound " + bound;
                        }
                        return value;
                    }
                    // fall through
                default:
                    problem = "unexpected call " + method;
                    throw new UnsupportedOperationException(method.toString());
            }
        }
    }
}
