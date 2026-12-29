package io.github.ike2117.wildycraft.client.teleport;

import net.minecraft.client.model.geom.ModelPart;
import org.jetbrains.annotations.Nullable;

/** A part of a model that can bend at a joint. Every {@link ModelPart} is one. */
public interface BentPart {
    @Nullable
    LimbBend wildycraft$bend();

    /** Lasts until the part is posed anew. */
    void wildycraft$setBend(@Nullable LimbBend bend);

    static BentPart of(ModelPart part) {
        return (BentPart) (Object) part;
    }

    /** Something worn on a limb, bent the way the limb is. {@code plates} must be a part that is kept, as its bent form is kept too. */
    static ModelPart worn(ModelPart plates, ModelPart limb) {
        LimbBend bend = of(limb).wildycraft$bend();
        return bend == null ? plates : bend.worn(plates);
    }
}
