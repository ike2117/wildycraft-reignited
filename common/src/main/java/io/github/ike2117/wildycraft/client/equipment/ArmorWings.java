package io.github.ike2117.wildycraft.client.equipment;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.ike2117.wildycraft.WildycraftMod;
import io.github.ike2117.wildycraft.client.teleport.BentPart;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.world.item.ItemStack;
//? if >=26.1 {
import net.minecraft.client.renderer.rendertype.RenderTypes;
//?} else {
/*import net.minecraft.client.renderer.RenderType;
*///?}

/** The small white wings on the Neitiznot helms and the Primordial boots. Local units are skin pixels, positive Y down. */
final class ArmorWings {
    private static final String TEXTURE = "textures/entity/armor_wings.png";
    //? if >=26.1 {
    static final net.minecraft.client.renderer.rendertype.RenderType TYPE = RenderTypes.entityCutout(WildycraftMod.id(TEXTURE));
    //?} else {
    /*static final RenderType TYPE = RenderType.entityCutout(WildycraftMod.id(TEXTURE));
    *///?}
    private static final ModelPart RIGHT_HELM = helm(-1);
    private static final ModelPart LEFT_HELM = helm(1);
    private static final ModelPart RIGHT_BOOT = boot(-1);
    private static final ModelPart LEFT_BOOT = boot(1);

    private ArmorWings() {
    }

    /** Pieces that have no wings are given as empty. */
    static void draw(HumanoidModel<?> model, ItemStack helm, ItemStack boots, PoseStack stack, PlateTarget target) {
        if (!helm.isEmpty()) {
            drawWing(RIGHT_HELM, model.head, stack, target, helm.hasFoil());
            drawWing(LEFT_HELM, model.head, stack, target, helm.hasFoil());
        }
        if (!boots.isEmpty()) {
            drawWing(RIGHT_BOOT, model.rightLeg, stack, target, boots.hasFoil());
            drawWing(LEFT_BOOT, model.leftLeg, stack, target, boots.hasFoil());
        }
    }

    private static void drawWing(ModelPart wing, ModelPart limb, PoseStack stack, PlateTarget target, boolean foil) {
        stack.pushPose();
        limb.translateAndRotate(stack);
        target.draw(BentPart.worn(wing, limb), stack, foil);
        stack.popPose();
    }

    /** A dark socket on the side of the helm and two feathers that lean outward. */
    private static ModelPart helm(int side) {
        CubeListBuilder wing = CubeListBuilder.create();
        box(wing, 0, side, 4.8F, -7.2F, -1.2F, .8F, 2.4F, 2.4F);
        box(wing, 8, side, 5.5F, -8.6F, -.9F, 1.6F, 3.2F, 1.8F);
        box(wing, 16, side, 6.2F, -10, -.6F, 1.4F, 1.5F, 1.2F);
        return bake(wing);
    }

    /** Two feathers on the outside of the ankle, swept back. */
    private static ModelPart boot(int side) {
        CubeListBuilder wing = CubeListBuilder.create();
        box(wing, 8, side, 2.9F, 5.6F, -.2F, .9F, 2.2F, 2);
        box(wing, 16, side, 3.4F, 4.3F, .6F, .8F, 1.6F, 1.8F);
        return bake(wing);
    }

    /** {@code x} counts outward from the middle of the limb. */
    private static void box(CubeListBuilder wing, int u, int side, float x, float y, float z, float w, float h, float d) {
        wing.texOffs(u, 0).mirror(side > 0).addBox(side > 0 ? x : -x - w, y, z, w, h, d);
    }

    private static ModelPart bake(CubeListBuilder cubes) {
        MeshDefinition mesh = new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("wing", cubes, PartPose.ZERO);
        return LayerDefinition.create(mesh, 32, 16).bakeRoot().getChild("wing");
    }
}
