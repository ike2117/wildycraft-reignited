package io.github.ike2117.wildycraft.client;

// From 26.1 the vanilla bobber renderer finds the rod hand with instanceof FishingRodItem, so the baited bobber reuses
// it. Before 26.1, vanilla (Fabric) only recognizes the vanilla rod and would draw the line from the wrong hand.
//? if <26.1 {
/*import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.github.ike2117.wildycraft.entity.BaitedFishHookEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.FishingRodItem;
import net.minecraft.world.phys.Vec3;
//? if <1.20.5 {
/^import org.joml.Matrix3f;
import org.joml.Matrix4f;
^///?}

/^*
 * The vanilla bobber renderer, unchanged except that any {@link FishingRodItem} in the main hand counts as the rod
 * holding the line, so the Baited Fishing Rod's line comes from the hand that holds it.
 ^/
public class BaitedFishHookRenderer extends EntityRenderer<BaitedFishHookEntity> {
    //? if >=1.20.5 {
    private static final ResourceLocation TEXTURE = ResourceLocation.withDefaultNamespace("textures/entity/fishing_hook.png");
    //?} else {
    /^private static final ResourceLocation TEXTURE = new ResourceLocation("textures/entity/fishing_hook.png");
    ^///?}
    private static final RenderType RENDER_TYPE = RenderType.entityCutout(TEXTURE);

    public BaitedFishHookRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(BaitedFishHookEntity hook, float entityYaw, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffers, int light) {
        Player player = hook.getPlayerOwner();
        if (player == null) {
            return;
        }
        poseStack.pushPose();
        poseStack.pushPose();
        poseStack.scale(0.5F, 0.5F, 0.5F);
        poseStack.mulPose(this.entityRenderDispatcher.cameraOrientation());
        //? if <1.20.5 {
        /^poseStack.mulPose(Axis.YP.rotationDegrees(180.0F));
        ^///?}
        PoseStack.Pose pose = poseStack.last();
        VertexConsumer bobber = buffers.getBuffer(RENDER_TYPE);
        vertex(bobber, pose, light, 0.0F, 0, 0, 1);
        vertex(bobber, pose, light, 1.0F, 0, 1, 1);
        vertex(bobber, pose, light, 1.0F, 1, 1, 0);
        vertex(bobber, pose, light, 0.0F, 1, 0, 0);
        poseStack.popPose();

        float swing = Mth.sin(Mth.sqrt(player.getAttackAnim(partialTick)) * (float) Math.PI);
        Vec3 hand = playerHandPos(player, swing, partialTick);
        double hookX = Mth.lerp(partialTick, hook.xo, hook.getX());
        double hookY = Mth.lerp(partialTick, hook.yo, hook.getY()) + 0.25D;
        double hookZ = Mth.lerp(partialTick, hook.zo, hook.getZ());
        float dx = (float) (hand.x - hookX);
        float dy = (float) (hand.y - hookY);
        float dz = (float) (hand.z - hookZ);
        VertexConsumer line = buffers.getBuffer(RenderType.lineStrip());
        PoseStack.Pose linePose = poseStack.last();
        for (int i = 0; i <= 16; ++i) {
            stringVertex(dx, dy, dz, line, linePose, fraction(i, 16), fraction(i + 1, 16));
        }
        poseStack.popPose();
        super.render(hook, entityYaw, partialTick, poseStack, buffers, light);
    }

    private Vec3 playerHandPos(Player player, float swing, float partialTick) {
        int side = player.getMainArm() == HumanoidArm.RIGHT ? 1 : -1;
        if (!(player.getMainHandItem().getItem() instanceof FishingRodItem)) {
            side = -side;
        }
        if (this.entityRenderDispatcher.options.getCameraType().isFirstPerson() && player == Minecraft.getInstance().player) {
            double fovScale = 960.0D / (double) this.entityRenderDispatcher.options.fov().get().intValue();
            Vec3 offset = this.entityRenderDispatcher.camera.getNearPlane()
                    .getPointOnPlane((float) side * 0.525F, -0.1F)
                    .scale(fovScale)
                    .yRot(swing * 0.5F)
                    .xRot(-swing * 0.7F);
            //? if >=1.20.5 {
            return player.getEyePosition(partialTick).add(offset);
            //?} else {
            /^return new Vec3(Mth.lerp(partialTick, player.xo, player.getX()) + offset.x,
                    Mth.lerp(partialTick, player.yo, player.getY()) + offset.y + (double) player.getEyeHeight(),
                    Mth.lerp(partialTick, player.zo, player.getZ()) + offset.z);
            ^///?}
        }
        float bodyYaw = Mth.lerp(partialTick, player.yBodyRotO, player.yBodyRot) * ((float) Math.PI / 180.0F);
        double sin = Mth.sin(bodyYaw);
        double cos = Mth.cos(bodyYaw);
        //? if >=1.20.5 {
        float scale = player.getScale();
        //?} else {
        /^float scale = 1.0F;
        ^///?}
        double sideOffset = (double) side * 0.35D * (double) scale;
        double forward = 0.8D * (double) scale;
        float crouch = player.isCrouching() ? -0.1875F : 0.0F;
        //? if >=1.20.5 {
        return player.getEyePosition(partialTick).add(-cos * sideOffset - sin * forward,
                (double) crouch - 0.45D * (double) scale, -sin * sideOffset + cos * forward);
        //?} else {
        /^return new Vec3(Mth.lerp(partialTick, player.xo, player.getX()) - cos * sideOffset - sin * forward,
                player.yo + (double) player.getEyeHeight() + (player.getY() - player.yo) * (double) partialTick - 0.45D
                        + (double) crouch,
                Mth.lerp(partialTick, player.zo, player.getZ()) - sin * sideOffset + cos * forward);
        ^///?}
    }

    private static float fraction(int numerator, int denominator) {
        return (float) numerator / (float) denominator;
    }

    private static void vertex(VertexConsumer consumer, PoseStack.Pose pose, int light, float x, int y, int u, int v) {
        //? if >=1.20.5 {
        consumer.addVertex(pose, x - 0.5F, (float) y - 0.5F, 0.0F)
                .setColor(-1)
                .setUv((float) u, (float) v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(light)
                .setNormal(pose, 0.0F, 1.0F, 0.0F);
        //?} else {
        /^Matrix4f matrix = pose.pose();
        Matrix3f normal = pose.normal();
        consumer.vertex(matrix, x - 0.5F, (float) y - 0.5F, 0.0F)
                .color(255, 255, 255, 255)
                .uv((float) u, (float) v)
                .overlayCoords(OverlayTexture.NO_OVERLAY)
                .uv2(light)
                .normal(normal, 0.0F, 1.0F, 0.0F)
                .endVertex();
        ^///?}
    }

    private static void stringVertex(float x, float y, float z, VertexConsumer consumer, PoseStack.Pose pose,
                                     float from, float to) {
        float px = x * from;
        float py = y * (from * from + from) * 0.5F + 0.25F;
        float pz = z * from;
        float nx = x * to - px;
        float ny = y * (to * to + to) * 0.5F + 0.25F - py;
        float nz = z * to - pz;
        float length = Mth.sqrt(nx * nx + ny * ny + nz * nz);
        nx /= length;
        ny /= length;
        nz /= length;
        //? if >=1.20.5 {
        consumer.addVertex(pose, px, py, pz).setColor(-16777216).setNormal(pose, nx, ny, nz);
        //?} else {
        /^consumer.vertex(pose.pose(), px, py, pz).color(0, 0, 0, 255).normal(pose.normal(), nx, ny, nz).endVertex();
        ^///?}
    }

    @Override
    public ResourceLocation getTextureLocation(BaitedFishHookEntity entity) {
        return TEXTURE;
    }
}
*///?}
