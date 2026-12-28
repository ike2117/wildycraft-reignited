package io.github.ike2117.wildycraft.client.teleport;

import java.util.List;
import java.util.Map;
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

    /**
     * Something worn on a limb, bent the way the limb is. While it is, this makes a new part around it: the game may only
     * draw it later, after the same thing was drawn on somebody else.
     */
    static ModelPart worn(ModelPart plates, ModelPart limb) {
        LimbBend bend = of(limb).wildycraft$bend();
        if (bend == null) {
            return plates;
        }
        ModelPart bent = new ModelPart(List.of(), Map.of("worn", plates));
        of(bent).wildycraft$setBend(bend);
        return bent;
    }
}
