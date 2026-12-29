package io.github.ike2117.wildycraft.qa;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.ike2117.wildycraft.client.teleport.BendingConsumer;
import io.github.ike2117.wildycraft.client.teleport.BentPart;
import io.github.ike2117.wildycraft.client.teleport.LimbBend;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.texture.OverlayTexture;

/** Parts of models that bend, drawn without a player. Everything here runs on the client thread. */
final class HomeBendTests {
    private static final int LIGHT = 0xF000F0;

    private HomeBendTests() {
    }

    /** A part with a joint of its own within one that bends, as another mod's model may have, bends along with the outer one. */
    static void nested() throws ReflectiveOperationException {
        ModelPart limb = limb();
        List<List<Object>> straight = draw(limb, Integer.MAX_VALUE);
        BentPart.of(limb).wildycraft$setBend(bend(1));
        List<List<Object>> bent = draw(limb, Integer.MAX_VALUE);
        QaContext.check(!bent.equals(straight) && bent.size() >= straight.size(), "the limb did not bend");
        BentPart.of(limb.getChild("inner")).wildycraft$setBend(bend(-1));
        QaContext.equal(draw(limb, Integer.MAX_VALUE), bent, "corners of a bent part with another one in it");
        QaContext.check(!BendingConsumer.INSTANCE.isBusy(), "still bending after the part");
    }

    /** Whatever throws in the middle of a part leaves neither the bending nor the stack changed. */
    static void broken() throws ReflectiveOperationException {
        ModelPart limb = limb();
        BentPart.of(limb).wildycraft$setBend(bend(1));
        List<List<Object>> whole = draw(limb, Integer.MAX_VALUE);
        for (int corners : new int[] {0, 5, whole.size() - 2}) {
            try {
                draw(limb, corners);
                throw new QaContext.QaFailure("drawing did not fail after " + corners + " corners");
            } catch (Full expected) {
                QaContext.check(!BendingConsumer.INSTANCE.isBusy(), "still bending after an error at corner " + corners);
            }
            QaContext.equal(draw(limb, Integer.MAX_VALUE), whole, "corners after an error at corner " + corners);
        }
    }

    /** What is worn gets one bent form for each limb, which is not made anew in every frame. */
    static void worn() throws ReflectiveOperationException {
        ModelPart plates = limb();
        ModelPart limb = limb();
        QaContext.check(BentPart.worn(plates, limb) == plates, "plates on a straight limb were replaced");
        LimbBend mine = bend(1);
        BentPart.of(limb).wildycraft$setBend(mine);
        ModelPart bent = BentPart.worn(plates, limb);
        QaContext.check(bent != plates && BentPart.of(bent).wildycraft$bend() == mine, "plates do not bend with their limb");
        QaContext.check(BentPart.worn(plates, limb) == bent, "plates get a new form in every frame");
        QaContext.check(BentPart.worn(limb(), limb) != bent, "two kinds of plates share a form");
        BentPart.of(limb).wildycraft$setBend(bend(-1));
        QaContext.check(BentPart.worn(plates, limb) != bent, "two limbs share a form, which the game may only draw later");
        QaContext.check(BentPart.of(bent).wildycraft$bend() == mine, "drawing another limb bent the first one anew");
    }

    private static ModelPart limb() {
        MeshDefinition mesh = new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("outer", CubeListBuilder.create().addBox(-2, 0, -2, 4, 12, 4), PartPose.ZERO)
                .addOrReplaceChild("inner", CubeListBuilder.create().addBox(-3, 0, -3, 6, 8, 6), PartPose.offset(0, 2, 0));
        return LayerDefinition.create(mesh, 64, 32).bakeRoot().getChild("outer");
    }

    private static LimbBend bend(float pitch) throws ReflectiveOperationException {
        LimbBend bend = new LimbBend();
        QaReflect.call(bend, "bend", 6F, 1F, pitch, 0F);
        return bend;
    }

    /** All corners of a part, unless there are more than {@code most}, which throws {@link Full}. */
    private static List<List<Object>> draw(ModelPart part, int most) {
        List<List<Object>> corners = new ArrayList<>();
        VertexConsumer out = (VertexConsumer) Proxy.newProxyInstance(VertexConsumer.class.getClassLoader(), new Class<?>[] {VertexConsumer.class},
                (self, method, args) -> {
                    if (corners.size() >= most) {
                        throw new Full();
                    }
                    corners.add(Arrays.asList(args));
                    return method.getReturnType() == void.class ? null : self;
                });
        PoseStack stack = new PoseStack();
        PoseStack.Pose before = stack.last();
        try {
            part.render(stack, out, LIGHT, OverlayTexture.NO_OVERLAY);
        } finally {
            QaContext.check(stack.last() == before, "the stack is not where it was");
        }
        return corners;
    }

    private static final class Full extends RuntimeException {
        private static final long serialVersionUID = 1;
    }
}
