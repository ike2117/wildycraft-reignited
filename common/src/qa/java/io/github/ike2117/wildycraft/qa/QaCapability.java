package io.github.ike2117.wildycraft.qa;

//? if <1.21 {
/*import io.github.ike2117.wildycraft.WildycraftMod;
import io.github.ike2117.wildycraft.equipment.WildyWhipItem;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.function.Consumer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/^*
 * A number that another mod keeps on both whips in a Forge capability, saved next to the item's tag. By reflection, as
 * the tests are compiled against the common code only.
 ^/
final class QaCapability {
    private static final ResourceLocation KEY = WildycraftMod.id("qa_number");
    private static final String FORGE = "net.minecraftforge.";
    /^* Where Forge saves the capabilities of an item. ^/
    private static final String SAVED = "ForgeCaps";
    private static final String NUMBER = "number";

    private QaCapability() {
    }

    /^* Every whip made during the action has the capability. ^/
    static void attached(QaContext.Action action) throws Exception {
        Throwable[] problem = new Throwable[1];
        Consumer<Object> attach = event -> {
            try {
                attach(event);
            } catch (ReflectiveOperationException e) {
                problem[0] = e;
            }
        };
        Object bus = Class.forName(FORGE + "common.MinecraftForge").getField("EVENT_BUS").get(null);
        Class<?> api = Class.forName(FORGE + "eventbus.api.IEventBus");
        Class<?> priority = Class.forName(FORGE + "eventbus.api.EventPriority");
        api.getMethod("addGenericListener", Class.class, priority, boolean.class, Class.class, Consumer.class).invoke(bus,
                ItemStack.class, priority.getField("NORMAL").get(null), false, Class.forName(FORGE + "event.AttachCapabilitiesEvent"), attach);
        try {
            action.run();
        } finally {
            api.getMethod("unregister", Object.class).invoke(bus, attach);
        }
        QaContext.check(problem[0] == null, "could not attach the capability: " + problem[0]);
    }

    private static void attach(Object event) throws ReflectiveOperationException {
        if (!(QaReflect.call(event, "getObject") instanceof ItemStack stack) || !WildyWhipItem.isWhip(stack)) {
            return;
        }
        Class<?> provider = Class.forName(FORGE + "common.capabilities.ICapabilitySerializable");
        Object nothing = Class.forName(FORGE + "common.util.LazyOptional").getMethod("empty").invoke(null);
        QaReflect.call(event, "addCapability", KEY,
                Proxy.newProxyInstance(provider.getClassLoader(), new Class<?>[] {provider}, new Number(nothing)));
    }

    static void write(ItemStack stack, int number) throws ReflectiveOperationException {
        CompoundTag value = new CompoundTag();
        value.putInt(NUMBER, number);
        CompoundTag capabilities = new CompoundTag();
        capabilities.put(KEY.toString(), value);
        QaReflect.call(stack, "deserializeCaps", capabilities);
    }

    /^* As it would be saved; 0 without the capability. ^/
    static int read(ItemStack stack) {
        return stack.save(new CompoundTag()).getCompound(SAVED).getCompound(KEY.toString()).getInt(NUMBER);
    }

    /^* What another mod's ICapabilitySerializable does. ^/
    private static final class Number implements InvocationHandler {
        private final Object nothing;
        private CompoundTag saved = new CompoundTag();

        private Number(Object nothing) {
            this.nothing = nothing;
        }

        @Override
        public Object invoke(Object proxy, Method method, Object[] args) {
            return switch (method.getName()) {
                case "getCapability" -> nothing;
                case "serializeNBT" -> saved.copy();
                case "deserializeNBT" -> {
                    saved = ((CompoundTag) args[0]).copy();
                    yield null;
                }
                case "hashCode" -> System.identityHashCode(proxy);
                case "equals" -> proxy == args[0];
                default -> throw new UnsupportedOperationException(method.getName());
            };
        }
    }
}
*///?}
