package io.github.ike2117.wildycraft.fabric.mixin;

import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import org.spongepowered.asm.mixin.Mixin;
//? if <26.1 {
/*import java.util.Map;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;
*///?}

/**
 * Before Fabric's MODIFY event, registration replaces the entire supplier. Vanilla stores frozen defaults in
 * instances and constructs a supplier from that map. Copy these entries intact, including other mods' modifiers.
 * The key changes from Attribute to Holder<Attribute> in 1.21, but both maps always come from the same version.
 */
@Mixin(AttributeSupplier.class)
public interface AttributeSupplierAccessor {
    //? if <26.1 {
    /*@Accessor("instances")
    Map<?, AttributeInstance> wildycraft$instances();

    @Invoker("<init>")
    static AttributeSupplier wildycraft$create(Map<?, AttributeInstance> instances) {
        throw new AssertionError("AttributeSupplier constructor invoker was not transformed");
    }
    *///?}
}
