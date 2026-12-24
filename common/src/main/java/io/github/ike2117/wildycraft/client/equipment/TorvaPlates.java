package io.github.ike2117.wildycraft.client.equipment;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.ike2117.wildycraft.WildycraftMod;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
//? if >=26.1 {
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
//?} else {
/*import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.ItemRenderer;
*///?}

/**
 * The 3D pack's layered Torva plate and Avernic sabatons, worn over the flat armor layer.
 * Local units are skin pixels, positive Y down and negative Z forward. Limbs are given for the right side.
 */
final class TorvaPlates {
    private static final String TEXTURE = "textures/entity/torva_plates.png";
    //? if >=26.1 {
    private static final net.minecraft.client.renderer.rendertype.RenderType TYPE = RenderTypes.entityCutout(WildycraftMod.id(TEXTURE));
    //?} else {
    /*private static final RenderType TYPE = RenderType.entityCutout(WildycraftMod.id(TEXTURE));
    *///?}
    private static final boolean[] SIDES = {false, true};
    private static final ModelPart HELM = helm();
    private static final ModelPart CUIRASS = cuirass();
    private static final ModelPart BELT = belt();
    private static final ModelPart RIGHT_ARM = arm(false);
    private static final ModelPart LEFT_ARM = arm(true);
    private static final ModelPart RIGHT_LEG = leg(false);
    private static final ModelPart LEFT_LEG = leg(true);
    private static final ModelPart RIGHT_BOOT = boot(false);
    private static final ModelPart LEFT_BOOT = boot(true);

    private TorvaPlates() {
    }

    /** Pieces that have no plates are given as empty. */
    static void draw(HumanoidModel<?> model, ItemStack helmet, ItemStack chest, ItemStack legs, ItemStack boots,
            //? if >=26.1 {
            PoseStack stack, SubmitNodeCollector out, int light) {
            //?} else {
            /*PoseStack stack, MultiBufferSource out, int light) {
            *///?}
        if (!helmet.isEmpty()) {
            boolean foil = helmet.hasFoil();
            draw(HELM, model.head, stack, out, light, foil);
        }
        if (!chest.isEmpty()) {
            boolean foil = chest.hasFoil();
            draw(CUIRASS, model.body, stack, out, light, foil);
            draw(RIGHT_ARM, model.rightArm, stack, out, light, foil);
            draw(LEFT_ARM, model.leftArm, stack, out, light, foil);
        }
        if (!legs.isEmpty()) {
            boolean foil = legs.hasFoil();
            draw(BELT, model.body, stack, out, light, foil);
            draw(RIGHT_LEG, model.rightLeg, stack, out, light, foil);
            draw(LEFT_LEG, model.leftLeg, stack, out, light, foil);
        }
        if (!boots.isEmpty()) {
            boolean foil = boots.hasFoil();
            draw(RIGHT_BOOT, model.rightLeg, stack, out, light, foil);
            draw(LEFT_BOOT, model.leftLeg, stack, out, light, foil);
        }
    }

    private static void draw(ModelPart plates, ModelPart limb, PoseStack stack,
            //? if >=26.1 {
            SubmitNodeCollector out, int light, boolean foil) {
            //?} else {
            /*MultiBufferSource out, int light, boolean foil) {
            *///?}
        stack.pushPose();
        limb.translateAndRotate(stack);
        //? if >=26.1 {
        out.submitModelPart(plates, stack, TYPE, light, OverlayTexture.NO_OVERLAY, null, false, foil);
        //?} else {
        /*plates.render(stack, ItemRenderer.getFoilBufferDirect(out, TYPE, false, foil), light, OverlayTexture.NO_OVERLAY);
        *///?}
        stack.popPose();
    }

    /** Rounded skull with a low comb between two short side blades, brows over a T-shaped slit, cheek plates and a lobster-tail neck. */
    private static ModelPart helm() {
        Plates plates = new Plates(false);
        plates.plate(0, 36, -4.1F, -10, -4.1F, 8.2F, 1.2F, 8.2F)
                .plate(42, 0, -5.4F, -8.6F, -5.4F, 10.8F, 1.3F, 10.8F)
                .plate(26, 14, -.8F, -11.3F, -5.9F, 1.6F, 4.3F, 6.3F)
                .plate(34, 45, -.8F, -10.9F, .4F, 1.6F, 2.9F, 4.2F)
                .plate(26, 45, -.8F, -9.6F, 4.4F, 1.6F, 6.2F, 1.9F)
                .turned(118, 45, -1.15F, -8, -6.3F, 2.3F, 2.3F, 1.3F, 0, 0, 45)
                .plate(86, 53, -5.1F, -6, -5.35F, 10.2F, 3.1F, .45F)
                .plate(112, 45, -.95F, -3.6F, -5.4F, 1.9F, 4.8F, .5F)
                .plate(36, 53, -5.5F, .1F, 4.9F, 11, 1.4F, 1.4F)
                .plate(62, 53, -5.2F, -6.9F, 4.9F, 10.4F, 2.5F, .5F)
                .plate(62, 53, -5.3F, -4.6F, 4.9F, 10.6F, 2.6F, .8F)
                .plate(62, 53, -5.4F, -2.2F, 4.9F, 10.8F, 2.6F, 1.1F);
        for (boolean left : SIDES) {
            plates.left = left;
            plates.turned(56, 58, -5.4F, -6.8F, -5.95F, 5, 1.4F, .95F, 0, 0, 15)
                    .turned(0, 62, -3.6F, -4.9F, -5.5F, 1.6F, .6F, .3F, 0, 0, 17)
                    .plate(46, 45, -5.6F, -3.3F, -5.8F, 4.65F, 4.5F, 1)
                    .plate(118, 0, -5.8F, -6.2F, -4.9F, .9F, 6.6F, 2.3F)
                    .plate(26, 0, -5.55F, -6.6F, -2.6F, .65F, 6.9F, 7)
                    .plate(0, 0, -5.9F, .1F, -5.6F, 1.1F, 1.4F, 11.3F)
                    .turned(104, 36, -6.36F, -7.99F, -2.35F, 1.3F, 3.4F, 3.5F, 0, 0, -7)
                    .turned(22, 53, -6.49F, -9.42F, -1.85F, 1, 1.6F, 2.5F, 0, 0, -7)
                    .turned(80, 58, -6.49F, -10.36F, -1.3F, .7F, 1.1F, 1.4F, 0, 0, -7);
        }
        return plates.bake();
    }

    /** Breastplate with a four-gem emblem on a V collar, two waist lames with chevrons, and a ridged back. */
    private static ModelPart cuirass() {
        Plates plates = new Plates(false);
        plates.plate(30, 53, -.55F, -.6F, -4.3F, 1.1F, 3, 1.3F)
                .turned(70, 45, -2, 2.3F, -4.8F, 4, 4, 1.6F, 0, 0, 45)
                .turned(20, 58, -1.6F, 2.7F, -5, 3.2F, 3.2F, 1, 0, 0, 45)
                .turned(124, 58, -.55F, 2.3F, -5.3F, 1.1F, 1.1F, .7F, 0, 0, 45)
                .turned(124, 58, -.55F, 5.2F, -5.3F, 1.1F, 1.1F, .7F, 0, 0, 45)
                .plate(38, 26, -5.2F, 7.2F, -3.6F, 10.4F, 2.8F, 7.2F)
                .plate(44, 14, -5.3F, 9.8F, -3.8F, 10.6F, 2.4F, 7.6F)
                .turned(14, 53, -1, .2F, 2.9F, 2, 2.6F, 1.7F, -7, 0, 0)
                .turned(14, 53, -.92F, 2.6F, 2.9F, 1.84F, 2.6F, 1.7F, -7, 0, 0)
                .turned(14, 53, -.84F, 5, 2.9F, 1.68F, 2.6F, 1.7F, -7, 0, 0)
                .turned(14, 53, -.76F, 7.4F, 2.9F, 1.52F, 2.6F, 1.7F, -7, 0, 0);
        for (boolean left : SIDES) {
            plates.left = left;
            plates.turned(58, 45, -4.9F, .6F, -3.7F, 4.7F, 4.8F, .8F, 0, 0, 8)
                    .turned(86, 58, -6.3F, 3.7F, -3.9F, 6.6F, 1.1F, 1.1F, 0, 0, 24)
                    .turned(114, 58, -3.6F, -.3F, -4.2F, 3.6F, .9F, 1.2F, 0, 0, 22)
                    .turned(124, 58, -1.95F, 3.75F, -5.3F, 1.1F, 1.1F, .7F, 0, 0, 45)
                    .turned(102, 58, -4.9F, 8, -4.2F, 5.1F, 1, .8F, 0, 0, -16)
                    .turned(102, 58, -4.9F, 10.5F, -4.4F, 5.1F, 1, .8F, 0, 0, -16)
                    .turned(58, 45, -4.9F, .4F, 2.9F, 4.3F, 5.2F, 1, 0, 0, 8)
                    .turned(86, 58, -6.3F, 4.1F, 2.8F, 6.6F, 1, 1.16F, 0, 0, 24);
        }
        return plates.bake();
    }

    /** Belt with a gem buckle. */
    private static ModelPart belt() {
        Plates plates = new Plates(false);
        plates.plate(0, 26, -5.4F, 11.6F, -3.9F, 10.8F, 1.6F, 7.8F)
                .turned(28, 58, -1.2F, 11.2F, -4.6F, 2.4F, 2.4F, 1, 0, 0, 45)
                .turned(124, 58, -.6F, 11.8F, -4.9F, 1.2F, 1.2F, .7F, 0, 0, 45);
        return plates.bake();
    }

    /** Four-lame pauldron with one short blade and inlaid gems, elbow band and vambrace. */
    private static ModelPart arm(boolean left) {
        return new Plates(left).turned(82, 36, -4.6F, -5, -3.2F, 4.2F, 1.4F, 6.4F, 0, 0, -13)
                .turned(82, 14, -5.2F, -3.9F, -4.1F, 6.2F, 2.3F, 8.2F, 0, 0, -13)
                .turned(86, 0, -5.6F, -1.9F, -4.5F, 6.8F, 2.5F, 9, 0, 0, -13)
                .turned(82, 14, -5.1F, .3F, -4, 6.1F, 2.5F, 8, 0, 0, -7)
                .turned(28, 58, -3.6F, -2.9F, -5, 2.8F, 2.4F, 1, 0, 0, -32)
                .turned(68, 58, -3.1F, -2.4F, -5.3F, 1.8F, 1.4F, .7F, 0, 0, -32)
                .turned(104, 45, -5.9F, -2.4F, -1.4F, .9F, 2.8F, 2.8F, 45, 0, 0)
                .turned(122, 53, -6.1F, -1.85F, -.85F, .6F, 1.7F, 1.7F, 45, 0, 0)
                .plate(0, 45, -4.3F, 3.8F, -3.25F, 5.6F, 1.2F, 6.5F)
                .plate(0, 14, -4.5F, 4.8F, -3.4F, 6, 4.6F, 6.8F)
                .plate(116, 36, -5, 5.2F, -1.8F, .8F, 3.8F, 3.6F)
                .plate(36, 58, -3, 5.4F, -3.8F, 3.2F, 3.2F, .8F)
                .plate(36, 58, -3, 5.4F, 3, 3.2F, 3.2F, .8F)
                .plate(32, 36, -4.3F, 9.3F, -3.2F, 5.6F, 1.9F, 6.4F)
                .turned(82, 45, -4.29F, -5.86F, -1.8F, 1.5F, 1.4F, 3.6F, 0, 0, -20)
                .turned(44, 58, -4.47F, -6.74F, -1.25F, 1.1F, 1.1F, 2.5F, 0, 0, -20)
                .turned(80, 58, -4.54F, -7.34F, -.7F, .7F, .8F, 1.4F, 0, 0, -20)
                .bake();
    }

    /** Front, back and side tassets, a pointed knee guard and a ridged greave. */
    private static ModelPart leg(boolean left) {
        return new Plates(left).turned(94, 45, -3, .6F, -3.9F, 4, 5, 1.2F, -8, 0, 0)
                .turned(94, 45, -3, .6F, 2.7F, 4, 5, 1.2F, 8, 0, 0)
                .turned(110, 14, -3.8F, .4F, -3.5F, 1.5F, 3, 7, 0, 0, 6)
                .turned(110, 14, -4.2F, 2.8F, -3.3F, 1.7F, 3, 6.6F, 0, 0, 6)
                .plate(102, 26, -2.8F, 5.6F, -3.4F, 4.4F, 2.4F, 6.6F)
                .turned(28, 58, -1.9F, 5, -4.2F, 2.8F, 2.8F, 1.2F, 0, 0, 45)
                .turned(74, 58, -1.4F, 5.5F, -4.6F, 1.8F, 1.8F, .8F, 0, 0, 45)
                .plate(0, 58, -2.5F, 8, -3.7F, 3.9F, 2.8F, .8F)
                .plate(52, 58, -1, 7.6F, -4.1F, 1, 3, .7F)
                .bake();
    }

    /** Avernic cuff, stepped toe lames with an ember inlay, sole and heel plate. */
    private static ModelPart boot(boolean left) {
        return new Plates(left).plate(58, 36, -3.3F, 7.9F, -3.5F, 5.05F, 1.3F, 7)
                .plate(0, 53, -3.2F, 9.6F, -4.3F, 4.95F, 2.6F, 1.5F)
                .plate(108, 53, -2.9F, 10.5F, -5.4F, 4.5F, 1.7F, 1.3F)
                .plate(6, 62, -1.6F, 9.9F, -4.7F, 2, .8F, .7F)
                .plate(74, 26, -3.25F, 11.8F, -5.6F, 5.05F, .5F, 9.1F)
                .plate(10, 58, -2.6F, 9.4F, 2.9F, 3.8F, 2.4F, .8F)
                .bake();
    }

    /** Collects plates for one body part. Left limbs mirror both the shapes and their texture. */
    private static final class Plates {
        private final MeshDefinition mesh = new MeshDefinition();
        private int count;
        private boolean left;

        private Plates(boolean left) {
            this.left = left;
        }

        private Plates plate(int u, int v, float x, float y, float z, float w, float h, float d) {
            return turned(u, v, x, y, z, w, h, d, 0, 0, 0);
        }

        /** Turns a plate about its center, in degrees. Its texture area covers whole pixels whatever its size. */
        private Plates turned(int u, int v, float x, float y, float z, float w, float h, float d, float pitch, float yaw, float roll) {
            int tw = texels(w);
            int th = texels(h);
            int td = texels(d);
            CubeListBuilder cube = CubeListBuilder.create().texOffs(u, v).mirror(left).addBox(-tw / 2F, -th / 2F, -td / 2F, tw, th, td,
                    new CubeDeformation((w - tw) / 2, (h - th) / 2, (d - td) / 2));
            int side = left ? -1 : 1;
            mesh.getRoot().addOrReplaceChild("plate" + count++, cube, PartPose.offsetAndRotation(side * (x + w / 2), y + h / 2, z + d / 2,
                    pitch * Mth.DEG_TO_RAD, side * yaw * Mth.DEG_TO_RAD, side * roll * Mth.DEG_TO_RAD));
            return this;
        }

        private static int texels(float size) {
            return Math.max(1, Mth.ceil(size - .26F));
        }

        private ModelPart bake() {
            return LayerDefinition.create(mesh, 128, 64).bakeRoot();
        }
    }
}
