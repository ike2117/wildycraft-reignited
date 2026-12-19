package io.github.ike2117.wildycraft.client.mob;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;

/** Geometry and poses from the 1.7.10 ModelScarabSwarm. */
public final class ScarabSwarmMobModel extends WildyMobModel {
    public ScarabSwarmMobModel() {
        super(layer().bakeRoot());
    }

    private static LayerDefinition layer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        for (int i = 0; i < 15; i++) root.addOrReplaceChild("scarab" + i, CubeListBuilder.create().texOffs(0, 0).addBox(0F, 0F, 0F, 1, 1, 2),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    protected void applyPose(MobAnimState anim) {
        for (int i = 0; i < 15; i++) {
            ModelPart scarab = part(root(), "scarab" + i);
            scarab.x = (float) (Math.random() - 0.5) * 16F;
            scarab.y = (float) Math.random() * 16F;
            scarab.z = (float) (Math.random() - 0.5) * 16F;
        }
    }
}
